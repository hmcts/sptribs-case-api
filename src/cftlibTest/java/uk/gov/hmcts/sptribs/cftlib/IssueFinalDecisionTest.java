package uk.gov.hmcts.sptribs.cftlib;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import io.github.artsok.RepeatedIfExceptionsTest;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.json.JSONObject;
import org.junit.jupiter.api.Assertions;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.ccd.document.am.model.DocumentUploadRequest;
import uk.gov.hmcts.reform.ccd.document.am.util.InMemoryMultipartFile;
import uk.gov.hmcts.sptribs.cftlib.action.Case;
import uk.gov.hmcts.sptribs.cftlib.util.Login;
import uk.gov.hmcts.sptribs.cftlib.util.Wiremock;
import uk.gov.hmcts.sptribs.common.service.PdfServiceClient;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.services.cdam.CaseDocumentClientApi;
import uk.gov.service.notify.NotificationClient;
import uk.gov.service.notify.SendEmailResponse;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.jayway.awaitility.Awaitility.await;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.cftlib.util.AssertionHelpers.textOptionsWithTimeout;
import static uk.gov.hmcts.sptribs.cftlib.util.PageHelpers.clickButton;
import static uk.gov.hmcts.sptribs.cftlib.util.PageHelpers.getRadioButtonByLabel;

/**
 * Issues a final decision with a notice uploaded in the same event, against the local CCD stack:
 * data store attaches the notice to the case, so CDAM only lets it be read once the event has
 * saved. The notice is joined with its guidance in the background and sent to the parties.
 * Notify and the correspondence PDF service are the only stand-ins.
 */
public class IssueFinalDecisionTest extends XuiTest {

    private static final int NOTICE_PAGES = 2;
    private static final int ANNEX_PAGES = 1;

    @MockitoBean
    private NotificationClient notificationClient;

    @MockitoBean
    private PdfServiceClient pdfServiceClient;

    @Autowired
    private NamedParameterJdbcTemplate db;

    @Autowired
    private CaseDocumentClientApi caseDocumentClient;

    @Autowired
    private IdamService idamService;

    @Autowired
    private AuthTokenGenerator serviceTokens;

    @RepeatedIfExceptionsTest
    public void issuesAFinalDecisionUploadedInTheSameEventAndSendsItWithItsGuidance() throws Exception {
        when(notificationClient.sendEmail(anyString(), anyString(), anyMap(), anyString())).thenAnswer(invocation ->
            new SendEmailResponse(sentEmail(invocation.getArgument(3))));
        when(pdfServiceClient.generateFromHtml(any(), any())).thenReturn(pdf(1));
        String annexUrl = storeAsSystemUser("Final-decision-annex.pdf", pdf(ANNEX_PAGES));
        Wiremock.stubFor(post(urlEqualTo("/api/template-renditions"))
            .willReturn(okJson("{\"renditionOutputLocation\": \"" + annexUrl + "\"}")));

        Page page = getPage();
        new Login(page).signInWithCaseworker();
        Case newCase = new Case(page);
        newCase.createCase();
        Matcher caseUrl = Pattern.compile("/case-details/(?:[^/]+/[^/]+/)?(\\d{16})").matcher(page.url());
        Assertions.assertTrue(caseUrl.find(), page.url());
        long reference = Long.parseLong(caseUrl.group(1));
        newCase.buildCase();
        // Listing and summarising a hearing needs judicial reference data, so the case is moved
        // straight to awaiting outcome.
        db.update("update ccd.case_data set state = 'AwaitingOutcome' where reference = :reference",
            Map.of("reference", reference));
        page.reload();

        newCase.startNextStepAction("Decision: Issue final decision");
        assertThat(page.locator("h1")).hasText("Create a final decision notice", textOptionsWithTimeout(30000));
        getRadioButtonByLabel(page, "Upload from your computer").click();
        clickButton(page, "Continue");
        assertThat(page.locator("h1")).hasText("Upload decision notice", textOptionsWithTimeout(30000));
        page.locator("textarea").first().fill("Final decision notice");
        Path notice = Files.createTempFile("final-decision-notice", ".pdf");
        Files.write(notice, pdf(NOTICE_PAGES));
        page.waitForResponse(response -> response.url().contains("/documentsv2"),
            () -> page.locator("input[type='file']").setInputFiles(notice));
        assertThat(page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Cancel upload"))).isDisabled();
        clickButton(page, "Continue");
        assertThat(page.locator("h2.heading-h2")).hasText("Check your answers", textOptionsWithTimeout(30000));
        clickButton(page, "Save and continue");
        assertThat(page.locator("ccd-markdown markdown h1"))
            .hasText("Final decision notice issued", textOptionsWithTimeout(60000));
        clickButton(page, "Close and Return to case details");
        Assertions.assertEquals("Case closed", newCase.getCaseStatus());

        await().atMost(2, TimeUnit.MINUTES).pollInterval(1, TimeUnit.SECONDS).until(() ->
            db.queryForList("""
                select n.status from final_decision_notification n
                join final_decision_issue i on i.job_key = n.job_key
                where i.case_reference_number = :reference
                """, Map.of("reference", reference), String.class).stream().allMatch("SENT"::equals)
                && issueStatus(reference).equals("READY"));

        String joinedUrl = db.queryForObject(
            "select document_url from final_decision_issue where case_reference_number = :reference",
            Map.of("reference", reference), String.class);
        try (PDDocument joined = Loader.loadPDF(readAsSystemUser(joinedUrl))) {
            assertThat(joined.getNumberOfPages()).isEqualTo(NOTICE_PAGES + ANNEX_PAGES);
        }

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> personalisation = ArgumentCaptor.forClass(Map.class);
        verify(notificationClient, atLeastOnce()).sendEmail(anyString(), anyString(), personalisation.capture(), anyString());
        assertThat(personalisation.getAllValues()).allSatisfy(vars -> {
            assertThat(vars.get("FinalDecisionNotice")).isInstanceOf(JSONObject.class);
            assertThat(vars.get("FinalDecisionGuidance")).isEqualTo("");
        });
    }

    private String issueStatus(long reference) {
        List<String> statuses = db.queryForList(
            "select status from final_decision_issue where case_reference_number = :reference",
            Map.of("reference", reference), String.class);
        return statuses.isEmpty() ? "" : statuses.getFirst();
    }

    private String storeAsSystemUser(String filename, byte[] pdf) {
        return caseDocumentClient.uploadDocuments(systemUser(), serviceTokens.generate(),
                new DocumentUploadRequest("RESTRICTED", "CriminalInjuriesCompensation", "ST_CIC",
                    List.of(new InMemoryMultipartFile(filename, pdf))))
            .getDocuments().getFirst().links.self.href;
    }

    private byte[] readAsSystemUser(String documentUrl) {
        UUID id = UUID.fromString(documentUrl.substring(documentUrl.lastIndexOf('/') + 1));
        return caseDocumentClient.getDocumentBinary(systemUser(), serviceTokens.generate(), id).getBody();
    }

    private String systemUser() {
        return idamService.retrieveSystemUpdateUserDetails().getAuthToken();
    }

    private static byte[] pdf(int pages) throws IOException {
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            for (int i = 0; i < pages; i++) {
                document.addPage(new PDPage());
            }
            document.save(out);
            return out.toByteArray();
        }
    }

    private static String sentEmail(String reference) {
        return new JSONObject()
            .put("id", UUID.randomUUID().toString())
            .put("reference", reference)
            .put("content", new JSONObject().put("body", "body").put("subject", "subject")
                .put("from_email", "tribunal@example.com"))
            .put("template", new JSONObject().put("id", UUID.randomUUID().toString()).put("version", 1)
                .put("uri", "https://example.com/template"))
            .toString();
    }
}
