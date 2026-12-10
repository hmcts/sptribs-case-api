package uk.gov.hmcts.sptribs.caseworker.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;
import uk.gov.hmcts.sptribs.IntegrationTestBase;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.caseworker.model.NoticeOption;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionResultWithoutHearing;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.LanguagePreference;
import uk.gov.hmcts.sptribs.ciccase.model.PartiesCIC;
import uk.gov.hmcts.sptribs.common.config.WebMvcConfig;
import uk.gov.hmcts.sptribs.common.repositories.DocumentsRepository;
import uk.gov.hmcts.sptribs.document.CaseDataDocumentService;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;
import uk.gov.hmcts.sptribs.idam.CICUser;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.notification.NotificationServiceCIC;
import uk.gov.hmcts.sptribs.notification.model.Party;
import uk.gov.hmcts.sptribs.testutil.IdamWireMock;
import uk.gov.hmcts.sptribs.testutil.TestConstants;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.sptribs.caseworker.util.ErrorConstants.SELECT_AT_LEAST_ONE_ERROR_MESSAGE;
import static uk.gov.hmcts.sptribs.ciccase.model.ApplicantCIC.APPLICANT_CIC;
import static uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType.EMAIL;
import static uk.gov.hmcts.sptribs.ciccase.model.RepresentativeCIC.REPRESENTATIVE;
import static uk.gov.hmcts.sptribs.ciccase.model.RespondentCIC.RESPONDENT;
import static uk.gov.hmcts.sptribs.ciccase.model.SubjectCIC.SUBJECT;
import static uk.gov.hmcts.sptribs.document.DocumentConstants.FINAL_DECISION_ANNEX_TEMPLATE_ID;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_DATE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_TIME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_VENUE_NAME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.formatter;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ABOUT_TO_START_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ABOUT_TO_SUBMIT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.AUTHORIZATION;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ISSUE_DECISION_WITHOUT_HEARING_FOOTER_MID_EVENT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ISSUE_DECISION_WITHOUT_HEARING_SELECT_RECIPIENTS_MID_EVENT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ISSUE_FINAL_DECISION_UPLOAD_MID_EVENT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SUBMITTED_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_AUTHORIZATION_TOKEN;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID_HYPHENATED;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.callbackRequest;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;
import static uk.gov.hmcts.sptribs.testutil.TestEventConstants.CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING;

@ExtendWith(SpringExtension.class)
@AutoConfigureMockMvc
@ContextConfiguration(initializers = {IdamWireMock.PropertiesInitializer.class})
public class CaseworkerIssueDecisionWithoutHearingIT extends IntegrationTestBase {

    private static final String CONFIRMATION_HEADER = "$.confirmation_header";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private WebMvcConfig webMvcConfig;

    @MockitoBean
    private IdamService idamService;

    @MockitoBean
    private CaseDataDocumentService caseDataDocumentService;

    @MockitoBean
    private NotificationServiceCIC notificationServiceCIC;

    @MockitoBean
    private DocumentsRepository documentsRepository;

    @BeforeAll
    static void setUp() {
        IdamWireMock.start();
    }

    @AfterAll
    static void tearDown() {
        IdamWireMock.stopAndReset();
    }

    @Test
    void shouldClearDecisionSignatureInAboutToStart() throws Exception {
        final CaseData caseData = caseData();
        caseData.setDecisionSignature("Old signature");

        final String response = postCallback(ABOUT_TO_START_URL, caseData);

        assertThatJson(response)
            .inPath("$.data.decisionSignature")
            .isString()
            .isEqualTo("");
    }

    @Test
    void shouldRenderDocumentWithNoHearingContentInFooterMidEvent() throws Exception {
        // No hearing list: the content must not depend on a completed hearing
        final CaseData caseData = CaseData.builder()
            .cicCase(CicCase.builder().fullName("Subject Name").build())
            .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                .finalDecisionNotice(NoticeOption.CREATE_FROM_TEMPLATE)
                .decisionTemplate(DecisionTemplate.ELIGIBILITY)
                .build())
            .decisionSignature("Tribunal Judge Farrelly")
            .decisionMainContent("main content")
            .build();

        when(idamService.retrieveUser(eq(TEST_AUTHORIZATION_TOKEN)))
            .thenReturn(new CICUser(TEST_AUTHORIZATION_TOKEN, UserInfo.builder().roles(List.of("caseworker-st_cic")).build()));
        when(caseDataDocumentService.renderDocument(
            anyMap(), any(), eq(DecisionTemplate.ELIGIBILITY.getId()), eq(LanguagePreference.ENGLISH), any(), any()
        )).thenReturn(document("decision.pdf"));

        final String response = postCallback(ISSUE_DECISION_WITHOUT_HEARING_FOOTER_MID_EVENT_URL, caseData);

        assertThatJson(response)
            .inPath("$.data.caseIssueFinalDecisionFinalDecisionDraft.document_filename")
            .isString()
            .isEqualTo("decision.pdf");

        @SuppressWarnings("unchecked")
        final ArgumentCaptor<Map<String, Object>> contentCaptor = ArgumentCaptor.forClass(Map.class);
        verify(caseDataDocumentService).renderDocument(
            contentCaptor.capture(), any(), eq(DecisionTemplate.ELIGIBILITY.getId()), eq(LanguagePreference.ENGLISH), any(), any()
        );
        assertThat(contentCaptor.getValue())
            .containsEntry(HEARING_DATE, LocalDate.now().format(formatter))
            .containsEntry(HEARING_VENUE_NAME, "In chambers")
            .containsEntry(HEARING_TIME, "");
    }

    @Test
    void shouldValidateUploadedDocumentInUploadMidEvent() throws Exception {
        final CaseData caseData = CaseData.builder()
            .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                .finalDecisionNotice(NoticeOption.UPLOAD_FROM_COMPUTER)
                .document(uploadedDocument())
                .build())
            .build();

        final String response = postCallback(ISSUE_FINAL_DECISION_UPLOAD_MID_EVENT_URL, caseData);

        assertThatJson(response)
            .inPath("$.errors")
            .isArray()
            .isEmpty();
    }

    @Test
    void shouldRequireAtLeastOneRecipientInSelectRecipientsMidEvent() throws Exception {
        final CaseData caseData = caseData();
        caseData.setCicCase(CicCase.builder()
            .fullName("Subject Name")
            .respondentName("Respondent Name")
            .build());

        final String response = postCallback(ISSUE_DECISION_WITHOUT_HEARING_SELECT_RECIPIENTS_MID_EVENT_URL, caseData);

        assertThatJson(response)
            .inPath("$.errors")
            .isArray()
            .containsExactly(SELECT_AT_LEAST_ONE_ERROR_MESSAGE);
    }

    @Test
    void shouldCloseCaseAndKeepFinalDecisionRecordInAboutToSubmitForTemplateRoute() throws Exception {
        final CaseData caseData = caseData();
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        caseData.setDecisionMainContent("main content");
        caseData.setDecisionSignature("Tribunal Judge Farrelly");
        caseData.setCicCase(CicCase.builder()
            .notifyPartySubject(Set.of(SUBJECT))
            .notifyPartyRespondent(Set.of(RESPONDENT))
            .build());
        caseData.setCaseIssueFinalDecision(CaseIssueFinalDecision.builder()
            .finalDecisionNotice(NoticeOption.CREATE_FROM_TEMPLATE)
            .decisionTemplate(DecisionTemplate.ELIGIBILITY)
            .finalDecisionDraft(document("decision.pdf"))
            .decisionOutcome(DecisionResultWithoutHearing.ALLOWED)
            .build());

        final String response = postCallback(ABOUT_TO_SUBMIT_URL, caseData);

        final JsonNode root = objectMapper.readTree(response);
        final JsonNode data = root.path("data");
        assertThat(root.path("state").asText()).isEqualTo("CaseClosed");
        assertThat(root.path("errors")).isEmpty();
        assertThat(data.path("caseIssueFinalDecisionDecisionOutcome").asText()).isEqualTo("Allowed");
        assertThat(data.path("caseIssueFinalDecisionFinalDecisionDate").asText()).isEqualTo(LocalDate.now().toString());
        assertThat(data.path("caseIssueFinalDecisionFinalDecisionNotice").asText()).isEqualTo("Create from a template");
        assertThat(data.path("caseIssueFinalDecisionFinalDecisionDraft").path("document_filename").asText())
            .isEqualTo("decision.pdf");
        assertThat(isAbsentOrNull(data.path("decisionMainContent"))).isTrue();
        assertThat(isAbsentOrNull(data.path("decisionSignature"))).isTrue();
        assertThat(data.path("cicCaseNotifyPartySubject")).hasSize(1);
        assertThat(data.path("cicCaseNotifyPartyRespondent")).hasSize(1);

        verify(documentsRepository).insertIgnoreDuplicate(
            any(), eq("url"), eq("decision.pdf"), any(), eq("TRIBUNAL_DIRECTION"), any(), any());
    }

    @Test
    void shouldSetCategoryAndKeepOutcomeInAboutToSubmitForUploadRoute() throws Exception {
        final CaseData caseData = caseData();
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        caseData.setCaseIssueFinalDecision(CaseIssueFinalDecision.builder()
            .finalDecisionNotice(NoticeOption.UPLOAD_FROM_COMPUTER)
            .document(uploadedDocument())
            .decisionOutcome(DecisionResultWithoutHearing.REFUSED)
            .build());

        final String response = postCallback(ABOUT_TO_SUBMIT_URL, caseData);

        final JsonNode root = objectMapper.readTree(response);
        final JsonNode data = root.path("data");
        assertThat(root.path("state").asText()).isEqualTo("CaseClosed");
        assertThat(data.path("caseIssueFinalDecisionDecisionOutcome").asText()).isEqualTo("Refused");
        assertThat(data.path("caseIssueFinalDecisionDocument").path("documentLink").path("category_id").asText())
            .isEqualTo("TD");
    }

    @Test
    void shouldNotifyOnlySelectedPartiesOnSubmitted() throws Exception {
        final CaseData caseData = caseData();
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        // Representative and applicant are on the case but not selected, so must not be notified
        caseData.setCicCase(contactableCicCase()
            .notifyPartySubject(Set.of(SUBJECT))
            .notifyPartyRespondent(Set.of(RESPONDENT))
            .build());
        caseData.setCaseIssueFinalDecision(CaseIssueFinalDecision.builder()
            .document(uploadedDocument())
            .decisionOutcome(DecisionResultWithoutHearing.ALLOWED)
            .build());

        when(caseDataDocumentService.renderDocument(
            anyMap(), any(), eq(FINAL_DECISION_ANNEX_TEMPLATE_ID), eq(LanguagePreference.ENGLISH), any(), any()
        )).thenReturn(document("annex.pdf"));

        final String response = postCallback(SUBMITTED_URL, caseData);

        assertThatJson(response)
            .inPath(CONFIRMATION_HEADER)
            .isString()
            .isEqualTo("# Decision notice issued \n## A notification has been sent to: Subject, Respondent");

        verify(caseDataDocumentService).renderDocument(
            anyMap(), any(), eq(FINAL_DECISION_ANNEX_TEMPLATE_ID), eq(LanguagePreference.ENGLISH), any(), any());
        verify(notificationServiceCIC).sendEmail(any(), anyList(), eq(TEST_CASE_ID_HYPHENATED), eq(Party.SUBJECT));
        verify(notificationServiceCIC).sendEmail(any(), anyList(), eq(TEST_CASE_ID_HYPHENATED), eq(Party.RESPONDENT));
        verifyNoMoreInteractions(notificationServiceCIC);
    }

    @Test
    void shouldReturnErrorBannerIfNotificationsFailOnSubmitted() throws Exception {
        // The annex is not rendered (mock returns null), so the final decision notification fails
        final CaseData caseData = caseData();
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        caseData.setCicCase(contactableCicCase()
            .notifyPartySubject(Set.of(SUBJECT))
            .notifyPartyRespondent(Set.of(RESPONDENT))
            .notifyPartyRepresentative(Set.of(REPRESENTATIVE))
            .notifyPartyApplicant(Set.of(APPLICANT_CIC))
            .build());

        final String response = postCallback(SUBMITTED_URL, caseData);

        assertThatJson(response)
            .inPath(CONFIRMATION_HEADER)
            .isString()
            .isEqualTo("# Issue decision notification failed \n## Please resend the notification");

        verifyNoMoreInteractions(notificationServiceCIC);
    }

    private String postCallback(String url, CaseData caseData) throws Exception {
        return mockMvc.perform(MockMvcRequestBuilders.post(url)
                .contentType(APPLICATION_JSON)
                .header(TestConstants.SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .content(objectMapper.writeValueAsString(callbackRequest(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING)))
                .accept(APPLICATION_JSON))
            .andExpect(status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();
    }

    private static boolean isAbsentOrNull(JsonNode node) {
        return node.isMissingNode() || node.isNull();
    }

    private static Document document(String filename) {
        return Document.builder().url("url").binaryUrl("binary url").filename(filename).build();
    }

    private static OrderDecisionUploadCICDocument uploadedDocument() {
        return OrderDecisionUploadCICDocument.builder()
            .documentLink(Document.builder().url("url").binaryUrl("binary").filename("filename.pdf").build())
            .build();
    }

    private static CicCase.CicCaseBuilder contactableCicCase() {
        return CicCase.builder()
            .caseSubcategory(CaseSubcategory.OTHER)
            .partiesCIC(Set.of(PartiesCIC.SUBJECT, PartiesCIC.APPLICANT, PartiesCIC.REPRESENTATIVE))
            .contactPreferenceType(EMAIL)
            .representativeContactDetailsPreference(EMAIL)
            .applicantContactDetailsPreference(EMAIL)
            .fullName("Test Name")
            .email("test@test.com")
            .representativeFullName("Rep Name")
            .representativeEmailAddress("representative@test.com")
            .respondentName("Respondent Name")
            .respondentEmail("respondent@test.com")
            .applicantFullName("Applicant Name")
            .applicantEmailAddress("applicant@test.com");
    }
}
