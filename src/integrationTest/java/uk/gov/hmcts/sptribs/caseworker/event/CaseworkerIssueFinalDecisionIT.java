package uk.gov.hmcts.sptribs.caseworker.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;
import uk.gov.hmcts.sptribs.IntegrationTestBase;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.LanguagePreference;
import uk.gov.hmcts.sptribs.ciccase.model.PartiesCIC;
import uk.gov.hmcts.sptribs.common.config.WebMvcConfig;
import uk.gov.hmcts.sptribs.common.repositories.DocumentsRepository;
import uk.gov.hmcts.sptribs.document.CaseDataDocumentService;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;
import uk.gov.hmcts.sptribs.idam.CICUser;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.manager.CaseDataITManager;
import uk.gov.hmcts.sptribs.notification.NotificationServiceCIC;
import uk.gov.hmcts.sptribs.testutil.IdamWireMock;
import uk.gov.hmcts.sptribs.testutil.TestConstants;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.json;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.sptribs.ciccase.model.ApplicantCIC.APPLICANT_CIC;
import static uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType.EMAIL;
import static uk.gov.hmcts.sptribs.ciccase.model.RepresentativeCIC.REPRESENTATIVE;
import static uk.gov.hmcts.sptribs.ciccase.model.RespondentCIC.RESPONDENT;
import static uk.gov.hmcts.sptribs.ciccase.model.SubjectCIC.SUBJECT;
import static uk.gov.hmcts.sptribs.document.DocumentConstants.FINAL_DECISION_ANNEX_TEMPLATE_ID;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ABOUT_TO_START_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ABOUT_TO_SUBMIT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.AUTHORIZATION;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ISSUE_FINAL_DECISION_MID_EVENT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ISSUE_FINAL_DECISION_UPLOAD_MID_EVENT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SUBMITTED_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_AUTHORIZATION_TOKEN;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID_HYPHENATED;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.callbackRequest;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;
import static uk.gov.hmcts.sptribs.testutil.TestEventConstants.CASEWORKER_ISSUE_FINAL_DECISION;
import static uk.gov.hmcts.sptribs.testutil.TestResourceUtil.expectedResponse;

@ExtendWith(SpringExtension.class)
@AutoConfigureMockMvc
@ContextConfiguration(initializers = {IdamWireMock.PropertiesInitializer.class})
public class CaseworkerIssueFinalDecisionIT extends IntegrationTestBase {
    private static final String NOTICE_URL = "http://dm-store/documents/7f0c4a1e-5b0a-4d0e-9a52-3c1b0f6a2d11";
    private static final String ANNEX_URL = "http://dm-store/documents/0b9e2c44-6f1d-4c3a-8e7b-9d5a1f2e3c40";
    private static final String CASEWORKER_ISSUE_FINAL_DECISION_MID_EVENT_RESPONSE =
        "classpath:responses/caseworker-issue-final-decision-mid-event-response.json";
    private static final String CASEWORKER_ISSUE_FINAL_DECISION_UPLOAD_MID_EVENT_RESPONSE =
        "classpath:responses/caseworker-issue-final-decision-upload-mid-event-response.json";
    private static final String CASEWORKER_ISSUE_FINAL_DECISION_ABOUT_TO_SUBMIT_RESPONSE =
        "classpath:responses/caseworker-issue-final-decision-about-to-submit-response.json";
    private static final String CONFIRMATION_HEADER = "$.confirmation_header";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private CaseDataITManager caseDataITManager;

    @Autowired
    private NamedParameterJdbcTemplate db;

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

        String response = mockMvc.perform(MockMvcRequestBuilders.post(ABOUT_TO_START_URL)
                .contentType(APPLICATION_JSON)
                .header(TestConstants.SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .content(objectMapper.writeValueAsString(
                    callbackRequest(
                        caseData,
                        CASEWORKER_ISSUE_FINAL_DECISION)))
                .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThatJson(response)
            .inPath("$.data.decisionSignature")
            .isString()
            .isEqualTo("");
    }

    @Test
    void shouldRenderFinalDecisionDocumentInMidEvent() throws Exception {
        final CaseIssueFinalDecision caseIssueFinalDecision = CaseIssueFinalDecision.builder()
            .decisionTemplate(DecisionTemplate.ELIGIBILITY)
            .build();

        final CaseData caseData = CaseData.builder()
            .caseIssueFinalDecision(caseIssueFinalDecision)
            .build();

        final CICUser user = new CICUser(
            TEST_AUTHORIZATION_TOKEN,
            UserInfo.builder()
                .roles(List.of("caseworker-st_cic"))
                .build()
        );

        Document document = Document.builder()
            .url("url")
            .binaryUrl("binary url")
            .filename("filename")
            .categoryId("category")
            .build();

        when(idamService.retrieveUser(eq(TEST_AUTHORIZATION_TOKEN)))
            .thenReturn(user);

        when(caseDataDocumentService.renderDocument(
            anyMap(),
            any(),
            eq(DecisionTemplate.ELIGIBILITY.getId()),
            eq(LanguagePreference.ENGLISH),
            any(),
            any()
        )).thenReturn(document);

        String response = mockMvc.perform(MockMvcRequestBuilders.post(ISSUE_FINAL_DECISION_MID_EVENT_URL)
                .contentType(APPLICATION_JSON)
                .header(TestConstants.SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .content(objectMapper.writeValueAsString(
                    callbackRequest(
                        caseData,
                        CASEWORKER_ISSUE_FINAL_DECISION)))
                .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThatJson(response)
            .when(IGNORING_EXTRA_FIELDS)
            .isEqualTo(json(expectedResponse(CASEWORKER_ISSUE_FINAL_DECISION_MID_EVENT_RESPONSE)));

        verify(caseDataDocumentService).renderDocument(
            anyMap(),
            any(),
            eq(DecisionTemplate.ELIGIBILITY.getId()),
            eq(LanguagePreference.ENGLISH),
            any(),
            any()
        );
    }

    @Test
    void shouldValidateUploadedDocumentInMidEvent() throws Exception {
        final OrderDecisionUploadCICDocument document = OrderDecisionUploadCICDocument.builder()
            .documentLink(Document.builder().url("url").binaryUrl("binary").filename("filename.pdf").build())
            .build();

        final CaseIssueFinalDecision caseIssueFinalDecision = CaseIssueFinalDecision.builder()
            .document(document)
            .build();

        final CaseData caseData = CaseData.builder()
            .caseIssueFinalDecision(caseIssueFinalDecision)
            .build();

        mockMvc.perform(MockMvcRequestBuilders.post(ISSUE_FINAL_DECISION_UPLOAD_MID_EVENT_URL)
                .contentType(APPLICATION_JSON)
                .header(TestConstants.SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .content(objectMapper.writeValueAsString(
                    callbackRequest(
                        caseData,
                        CASEWORKER_ISSUE_FINAL_DECISION)))
                .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andExpect(
                content().json(expectedResponse(CASEWORKER_ISSUE_FINAL_DECISION_UPLOAD_MID_EVENT_RESPONSE))
            );
    }

    @Test
    void shouldSetCategoryIdOnDecisionDocumentInAboutToSubmit() throws Exception {
        final OrderDecisionUploadCICDocument document = OrderDecisionUploadCICDocument.builder()
            .documentLink(Document.builder().url(NOTICE_URL).binaryUrl(NOTICE_URL + "/binary").filename("filename.pdf").build())
            .build();

        final CaseIssueFinalDecision caseIssueFinalDecision = CaseIssueFinalDecision.builder()
            .document(document)
            .build();

        final CaseData caseData = CaseData.builder()
            .caseIssueFinalDecision(caseIssueFinalDecision)
            .hyphenatedCaseRef(TEST_CASE_ID_HYPHENATED)
            .build();

        caseDataITManager.addCaseData(TEST_CASE_ID, "AwaitingOutcome", "{}");
        when(caseDataDocumentService.renderDocument(anyMap(), any(), eq(FINAL_DECISION_ANNEX_TEMPLATE_ID), any(), any(), any()))
            .thenReturn(Document.builder().url(ANNEX_URL).binaryUrl(ANNEX_URL + "/binary").filename("annex.pdf").build());

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders.post(ABOUT_TO_SUBMIT_URL)
                .contentType(APPLICATION_JSON)
                .header(TestConstants.SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .content(objectMapper.writeValueAsString(
                    callbackRequest(
                        caseData,
                        CASEWORKER_ISSUE_FINAL_DECISION)))
                .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn();

        String actualResponse = result.getResponse().getContentAsString();
        assertThatJson(actualResponse).isEqualTo(expectedResponse(CASEWORKER_ISSUE_FINAL_DECISION_ABOUT_TO_SUBMIT_RESPONSE));

        // The notice and its guidance are joined in the background, then sent.
        assertThat(db.queryForList("select job_key from bundling.doc_job where case_reference = :case",
            Map.of("case", TEST_CASE_ID), String.class)).singleElement().asString().startsWith("final-decision-");
        assertThat(db.queryForList("select party from final_decision_notification", Map.of(), String.class))
            .containsExactly("SUBJECT", "RESPONDENT");
        verifyNoInteractions(notificationServiceCIC);
    }

    @Test
    void shouldSayNotificationsWillBeSentOnSubmitted() throws Exception {
        final OrderDecisionUploadCICDocument cicDocument = OrderDecisionUploadCICDocument.builder()
            .documentLink(Document.builder().url("url").binaryUrl("binary").filename("filename.pdf").build())
            .build();

        CaseIssueFinalDecision caseIssueFinalDecision = CaseIssueFinalDecision.builder()
            .document(cicDocument)
            .build();

        final CaseData caseData = caseData();
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        caseData.setCicCase(
            CicCase.builder()
                .caseSubcategory(CaseSubcategory.OTHER)
                .partiesCIC(Set.of(PartiesCIC.SUBJECT, PartiesCIC.APPLICANT, PartiesCIC.REPRESENTATIVE))
                .notifyPartySubject(Set.of(SUBJECT))
                .notifyPartyRespondent(Set.of(RESPONDENT))
                .notifyPartyRepresentative(Set.of(REPRESENTATIVE))
                .notifyPartyApplicant(Set.of(APPLICANT_CIC))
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
                .applicantEmailAddress("applicant@test.com")
                .build()
        );
        caseData.setCaseIssueFinalDecision(caseIssueFinalDecision);

        String response = mockMvc.perform(MockMvcRequestBuilders.post(SUBMITTED_URL)
                .contentType(APPLICATION_JSON)
                .header(TestConstants.SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
                .content(objectMapper.writeValueAsString(
                    callbackRequest(
                        caseData,
                        CASEWORKER_ISSUE_FINAL_DECISION)))
                .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThatJson(response)
            .inPath(CONFIRMATION_HEADER)
            .isString()
            .contains("# Final decision notice issued \n"
                + "## A notification will be sent to: Subject, Respondent, Representative, Applicant");

        verifyNoInteractions(notificationServiceCIC);
    }
}
