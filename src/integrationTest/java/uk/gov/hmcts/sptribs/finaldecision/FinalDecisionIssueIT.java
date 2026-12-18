package uk.gov.hmcts.sptribs.finaldecision;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.support.TransactionTemplate;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJob;
import uk.gov.hmcts.ccd.sdk.doctoolkit.UploadedDoc;
import uk.gov.hmcts.ccd.sdk.testing.CcdEventTestSupport;
import uk.gov.hmcts.ccd.sdk.testing.EnableCcdEventTesting;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.IntegrationTestBase;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.caseworker.model.NoticeOption;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType;
import uk.gov.hmcts.sptribs.ciccase.model.PartiesCIC;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.casetype.CriminalInjuriesCompensationData;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static com.github.tomakehurst.wiremock.stubbing.Scenario.STARTED;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_ISSUE_FINAL_DECISION;

/**
 * Issuing a final decision through the SDK's event runtime, against a real database, with the doc
 * toolkit's worker and the scheduler running. Notify, IDAM's token endpoint and the PDF service
 * are HTTP stubs; CDAM is the SDK test support's.
 */
@EnableCcdEventTesting
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "uk.gov.notify.api.sptribskey=test-26785a09-ab16-4eb0-8407-a37497a57506-3d844edf-8d35-48ac-975b-e847b4f122b0",
    "db-scheduler.executor-enabled=true",
    "db-scheduler.polling-interval-seconds=1",
    "db-scheduler.threads=2",
    "final-decision.notification.backoff-delay=1s"
})
class FinalDecisionIssueIT extends IntegrationTestBase {

    private static final WireMockServer STUBS = new WireMockServer(wireMockConfig().dynamicPort().globalTemplating(true));

    private static final String EMAIL = "/v2/notifications/email";
    private static final String SUBJECT = "subject@example.com";
    private static final String RESPONDENT = "appeals.team@cica.gov.uk";
    private static final String REPRESENTATIVE = "representative@example.com";
    private static final String APPLICANT = "applicant@example.com";
    private static final Duration WAIT = Duration.ofSeconds(30);

    private static CcdEventTestSupport.Actor systemUser;

    static {
        STUBS.start();
    }

    @DynamicPropertySource
    static void stubs(DynamicPropertyRegistry registry) {
        registry.add("idam.api.url", STUBS::baseUrl);
        registry.add("uk.gov.notify.api.baseUrl", STUBS::baseUrl);
        registry.add("pdf.api.url", STUBS::baseUrl);
    }

    @Autowired
    private CcdEventTestSupport<CriminalInjuriesCompensationData, State> events;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private FinalDecisionNotice handler;

    @Autowired
    private ObjectMapper objectMapper;

    private CcdEventTestSupport.Actor caseworker;

    @BeforeEach
    void stubServices() {
        STUBS.resetAll();
        jdbc.update("delete from scheduled_tasks");
        if (systemUser == null) {
            // Registered once: IDAM tokens are cached for the context's life.
            systemUser = events.registerActor("System", "Update", "caseworker", "caseworker-sptribs-systemupdate");
        }
        caseworker = events.registerActor("Case", "Worker", "caseworker-st_cic", "caseworker-st_cic-caseworker");

        STUBS.stubFor(post(urlEqualTo("/o/token")).willReturn(okJson("""
            {"access_token": "%s", "token_type": "Bearer", "expires_in": 28800}
            """.formatted(systemUser.authorisation().substring("Bearer ".length())))));
        STUBS.stubFor(post(urlEqualTo(EMAIL)).willReturn(notifyResponse()));
        STUBS.stubFor(post(urlEqualTo("/v2/notifications/letter")).willReturn(notifyResponse()));
        STUBS.stubFor(post(urlEqualTo("/pdfs")).willReturn(aResponse()
            .withHeader("Content-Type", "application/pdf").withBody(pdf("Correspondence"))));
    }

    @Test
    void sendsTheNoticeJoinedWithItsGuidanceToEachParty() throws IOException {
        final long reference = issue(caseData(CaseSubcategory.OTHER, Set.of()));

        awaitEmails(2);
        assertThat(emailsTo(SUBJECT)).hasSize(1);
        assertThat(emailsTo(RESPONDENT)).hasSize(1);

        assertThat(documentTypes(reference)).containsExactlyInAnyOrderEntriesOf(Map.of(
            "Final-decision-notice.pdf", "FINAL_DECISION",
            "Final-decision-notice-with-guidance.pdf", "FINAL_DECISION_WITH_GUIDANCE"));

        CriminalInjuriesCompensationData view = events.view(reference);
        assertThat(view.getFinalDecisionWithGuidance().getFilename()).isEqualTo("Final-decision-notice-with-guidance.pdf");
        assertThat(view.getCaseIssueFinalDecision().getDocument().getDocumentLink().getCategoryId()).isEqualTo("TD");

        for (LoggedRequest email : emailsTo(SUBJECT, RESPONDENT)) {
            JsonNode personalisation = objectMapper.readTree(email.getBodyAsString()).path("personalisation");
            byte[] attached = Base64.getDecoder().decode(personalisation.path("FinalDecisionNotice").path("file").asText());
            try (PDDocument pdf = Loader.loadPDF(attached)) {
                assertThat(pdf.getNumberOfPages()).isEqualTo(3);
                String text = new PDFTextStripper().getText(pdf);
                assertThat(text).containsSubsequence("Final decision notice", "DECISION NOTICE NOTES");
            }
            assertThat(personalisation.path("FinalDecisionGuidance").asText()).isEmpty();
        }
        assertThat(scheduledTasks()).isZero();
    }

    @Test
    void leavesOutTheSubjectOfAFatalCaseAndSendsToTheRepresentativeAndApplicantOnIt() {
        issue(caseData(CaseSubcategory.FATAL, Set.of(PartiesCIC.REPRESENTATIVE, PartiesCIC.APPLICANT)));

        awaitEmails(3);
        assertThat(emailsTo(RESPONDENT)).hasSize(1);
        assertThat(emailsTo(REPRESENTATIVE)).hasSize(1);
        assertThat(emailsTo(APPLICANT)).hasSize(1);
        assertThat(emailsTo(SUBJECT)).isEmpty();
    }

    @Test
    void leavesOutTheSubjectOfAMinorCaseAndPartiesNotOnIt() {
        issue(caseData(CaseSubcategory.MINOR, Set.of(PartiesCIC.REPRESENTATIVE)));

        awaitEmails(2);
        assertThat(emailsTo(RESPONDENT)).hasSize(1);
        assertThat(emailsTo(REPRESENTATIVE)).hasSize(1);
        assertThat(emailsTo(SUBJECT, APPLICANT)).isEmpty();
    }

    @Test
    void sendsANotificationThatFailedOnRetryAndTheOthersOnce() {
        STUBS.stubFor(post(urlEqualTo(EMAIL)).atPriority(1)
            .withRequestBody(matchingJsonPath("$.email_address", equalTo(RESPONDENT)))
            .inScenario("respondent").whenScenarioStateIs(STARTED).willSetStateTo("failed once")
            .willReturn(aResponse().withStatus(500).withBody("{\"errors\": []}")));

        issue(caseData(CaseSubcategory.OTHER, Set.of(PartiesCIC.REPRESENTATIVE)));

        awaitEmails(4);
        await().during(Duration.ofSeconds(3)).atMost(WAIT).until(this::scheduledTasks, count -> count == 0);
        assertThat(emailsTo(RESPONDENT)).hasSize(2);
        assertThat(emailsTo(SUBJECT)).hasSize(1);
        assertThat(emailsTo(REPRESENTATIVE)).hasSize(1);
    }

    @Test
    void schedulesNothingWhenTheJoinedDocumentIsNotSaved() {
        long reference = events.seed(State.CaseClosed, caseData(CaseSubcategory.OTHER, Set.of()));
        Document joined = events.documents().store("Final-decision-notice-with-guidance.pdf");

        try {
            transactions.executeWithoutResult(status -> {
                handler.completed(new DocJob(reference, FinalDecisionNotice.KEY_PREFIX + UUID.randomUUID(), 1),
                    new UploadedDoc(joined, 2, List.of()));
                assertThat(scheduledTasks()).isEqualTo(2);
                throw new IllegalStateException("after scheduling");
            });
        } catch (IllegalStateException expected) {
            assertThat(expected).hasMessage("after scheduling");
        }

        assertThat(scheduledTasks()).isZero();
        assertThat(documentTypes(reference)).isEmpty();
    }

    @Test
    void sendsNothingWhenTheNoticeCannotBeJoined() {
        CriminalInjuriesCompensationData caseData = caseData(CaseSubcategory.OTHER, Set.of());
        Document missing = Document.builder()
            .url("http://dm-store/documents/" + UUID.randomUUID())
            .filename("Missing.pdf")
            .build();
        missing.setBinaryUrl(missing.getUrl() + "/binary");
        caseData.getCaseIssueFinalDecision().setDocument(
            OrderDecisionUploadCICDocument.builder().documentLink(missing).build());

        long reference = issue(caseData);

        await().atMost(WAIT).until(() -> pendingJoins(reference), count -> count == 0);
        assertThat(documentTypes(reference)).containsOnlyKeys("Missing.pdf");
        assertThat(scheduledTasks()).isZero();
        assertThat(STUBS.findAll(postRequestedFor(urlEqualTo(EMAIL)))).isEmpty();
    }

    private long issue(CriminalInjuriesCompensationData caseData) {
        long reference = events.caseType().allocateReference();
        caseData.setHyphenatedCaseRef(hyphenated(reference));
        events.seedCase(State.AwaitingOutcome, caseData).reference(reference).insert();

        var result = events.event(reference, CASEWORKER_ISSUE_FINAL_DECISION, caseData)
            .as(caseworker)
            .submitExpectingSuccess();

        assertThat(result.state()).isEqualTo(State.CaseClosed);
        assertThat(result.confirmationHeader()).contains("Final decision notice issued", "A notification will be sent to: ");
        return reference;
    }

    private CriminalInjuriesCompensationData caseData(CaseSubcategory subcategory, Set<PartiesCIC> parties) {
        Document notice = events.documents().store("Final-decision-notice.pdf", "application/pdf",
            pdf("Final decision notice"));

        CicCase cicCase = CicCase.builder()
            .caseSubcategory(subcategory)
            .partiesCIC(parties)
            .fullName("Sam Subject")
            .email(SUBJECT)
            .contactPreferenceType(ContactPreferenceType.EMAIL)
            .representativeFullName("Rory Representative")
            .representativeEmailAddress(REPRESENTATIVE)
            .representativeContactDetailsPreference(ContactPreferenceType.EMAIL)
            .applicantFullName("Alex Applicant")
            .applicantEmailAddress(APPLICANT)
            .build();

        CriminalInjuriesCompensationData caseData = new CriminalInjuriesCompensationData();
        caseData.setCicCase(cicCase);
        caseData.setCaseIssueFinalDecision(CaseIssueFinalDecision.builder()
            .finalDecisionNotice(NoticeOption.UPLOAD_FROM_COMPUTER)
            .document(OrderDecisionUploadCICDocument.builder().documentLink(notice).build())
            .build());
        return caseData;
    }

    private void awaitEmails(int count) {
        await().atMost(WAIT).until(() -> STUBS.findAll(postRequestedFor(urlEqualTo(EMAIL))).size() >= count);
        await().atMost(WAIT).until(this::scheduledTasks, tasks -> tasks == 0);
    }

    private List<LoggedRequest> emailsTo(String... addresses) {
        List<String> wanted = List.of(addresses);
        return STUBS.findAll(postRequestedFor(urlEqualTo(EMAIL))).stream()
            .filter(request -> wanted.contains(address(request)))
            .toList();
    }

    private String address(LoggedRequest request) {
        try {
            return objectMapper.readTree(request.getBodyAsString()).path("email_address").asText();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private Map<String, String> documentTypes(long reference) {
        return jdbc.query("""
                select d.document_filename, t.code
                from case_documents d join case_document_types t on t.id = d.case_document_type_id
                where d.case_reference_number = ?
                """,
            rs -> {
                Map<String, String> types = new HashMap<>();
                while (rs.next()) {
                    types.put(rs.getString(1), rs.getString(2));
                }
                return types;
            },
            reference);
    }

    private int scheduledTasks() {
        return jdbc.queryForObject("select count(*) from scheduled_tasks", Integer.class);
    }

    private int pendingJoins(long reference) {
        return jdbc.queryForObject("select count(*) from bundling.doc_job where case_reference = ?",
            Integer.class, reference);
    }

    private static String hyphenated(long reference) {
        return String.valueOf(reference).replaceAll("(\\d{4})(?=\\d)", "$1-");
    }

    private static ResponseDefinitionBuilder notifyResponse() {
        return aResponse().withStatus(201).withHeader("Content-Type", "application/json").withBody("""
            {
              "id": "{{randomValue type='UUID'}}",
              "reference": "{{jsonPath request.body '$.reference'}}",
              "content": {"body": "Body", "subject": "Subject", "from_email": "tribunal@example.com"},
              "template": {"id": "{{randomValue type='UUID'}}", "version": 1, "uri": "https://example.com"}
            }
            """);
    }

    private static byte[] pdf(String text) {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream content = new PDPageContentStream(document, page)) {
                content.beginText();
                content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                content.newLineAtOffset(72, 700);
                content.showText(text);
                content.endText();
            }
            document.save(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
