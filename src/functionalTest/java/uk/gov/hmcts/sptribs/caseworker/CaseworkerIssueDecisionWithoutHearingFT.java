package uk.gov.hmcts.sptribs.caseworker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.response.Response;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import uk.gov.hmcts.sptribs.document.model.DocumentEntity;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.notification.persistence.CorrespondenceEntity;
import uk.gov.hmcts.sptribs.testutil.FunctionalTestSuite;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.json;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.OK;
import static uk.gov.hmcts.sptribs.caseworker.util.ErrorConstants.SELECT_AT_LEAST_ONE_ERROR_MESSAGE;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING;
import static uk.gov.hmcts.sptribs.testutil.CaseDataUtil.caseData;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ABOUT_TO_START_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ABOUT_TO_SUBMIT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ERRORS;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SUBMITTED_URL;
import static uk.gov.hmcts.sptribs.testutil.TestResourceUtil.expectedResponse;

@SpringBootTest
public class CaseworkerIssueDecisionWithoutHearingFT extends FunctionalTestSuite {
    private static final String FOOTER_MID_EVENT_URL = "callbacks/mid-event?page=issueDecisionWithoutHearingAddDocumentFooter";
    private static final String UPLOAD_MID_EVENT_URL = "callbacks/mid-event?page=issueFinalDecisionUpload";
    private static final String SELECT_RECIPIENTS_MID_EVENT_URL =
        "callbacks/mid-event?page=issueDecisionWithoutHearingSelectRecipients";

    private static final String REQUEST_ABOUT_TO_START = "classpath:request/casedata/ccd-callback-casedata-general.json";
    private static final String CALLBACK_REQUEST =
        "classpath:request/casedata/ccd-callback-casedata-caseworker-issue-decision-without-hearing-callback-request.json";
    private static final String UPLOAD_DOCUMENT_CALLBACK_REQUEST =
        "classpath:request/casedata/ccd-callback-casedata-caseworker-issue-decision-without-hearing-upload-document-callback-request.json";
    private static final String REQUEST_SUBMITTED_PATH =
        "classpath:request/casedata/ccd-callback-casedata-caseworker-issue-decision-without-hearing-submitted.json";
    private static final String REQUEST_SUBMITTED_UNHAPPY_PATH =
        "classpath:request/casedata/ccd-callback-casedata-caseworker-issue-decision-without-hearing-unhappy-no-address-submitted.json";

    private static final String RESPONSE_MID_EVENT =
        "classpath:responses/response-caseworker-issue-decision-without-hearing-mid-event.json";

    private static final String DECISION_SIGNATURE = "$.data.decisionSignature";
    private static final String STATE = "$.state";
    private static final String CONFIRMATION_HEADER = "$.confirmation_header";
    private static final long FINAL_DECISION_CASE_DOCUMENT_TYPE_ID = 6L;

    private final ObjectMapper jsonMapper = new ObjectMapper();

    @Test
    public void shouldClearDecisionSignatureWhenAboutToStartCallbackIsInvoked() throws Exception {
        final Map<String, Object> caseData = caseData(REQUEST_ABOUT_TO_START);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, ABOUT_TO_START_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(DECISION_SIGNATURE)
            .isString()
            .isEmpty();
    }

    @Test
    public void shouldRenderDecisionDocumentWithoutAHearingWhenFooterMidEventCallbackIsInvoked() throws Exception {
        // The request has no hearing list: rendering must not depend on a completed hearing
        final Map<String, Object> caseData = caseData(CALLBACK_REQUEST);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, FOOTER_MID_EVENT_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .when(IGNORING_EXTRA_FIELDS)
            .isEqualTo(json(expectedResponse(RESPONSE_MID_EVENT)));
    }

    @Test
    public void shouldGiveNoErrorsWithValidDocumentWhenUploadMidEventCallbackIsInvoked() throws Exception {
        final Map<String, Object> caseData = caseData(UPLOAD_DOCUMENT_CALLBACK_REQUEST);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, UPLOAD_MID_EVENT_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(ERRORS)
            .isArray()
            .isEmpty();
    }

    @Test
    public void shouldRequireARecipientWhenSelectRecipientsMidEventCallbackIsInvokedWithNoneSelected() throws Exception {
        final Map<String, Object> caseData = new HashMap<>();
        caseData.put("cicCaseFullName", "Testing subject");
        final Response response =
            triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, SELECT_RECIPIENTS_MID_EVENT_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(ERRORS)
            .isArray()
            .containsExactly(SELECT_AT_LEAST_ONE_ERROR_MESSAGE);
    }

    @Test
    public void shouldCloseCaseAndSaveFinalDecisionDocumentWhenAboutToSubmitIsInvokedForDocumentCreatedFromTemplate()
        throws Exception {
        final Map<String, Object> caseData = caseData(CALLBACK_REQUEST);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, ABOUT_TO_SUBMIT_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(STATE)
            .isString()
            .isEqualTo("CaseClosed");

        final JsonNode data = jsonMapper.readTree(response.asString()).path("data");
        assertThat(data.path("caseIssueFinalDecisionFinalDecisionDate").asText()).isEqualTo(LocalDate.now().toString());
        assertThat(data.path("caseIssueFinalDecisionDecisionOutcome").asText()).isEqualTo("Allowed");
        assertThat(isAbsentOrNull(data.path("decisionMainContent"))).isTrue();
        assertThat(isAbsentOrNull(data.path("decisionSignature"))).isTrue();
        assertThat(data.path("cicCaseNotifyPartySubject")).hasSize(1);
        assertThat(data.path("cicCaseNotifyPartyRespondent")).hasSize(1);

        assertSingleFinalDecisionDocumentSaved(caseData);
    }

    @Test
    public void shouldCloseCaseAndSaveFinalDecisionDocumentWhenAboutToSubmitIsInvokedForUploadedDocument() throws Exception {
        final Map<String, Object> caseData = caseData(UPLOAD_DOCUMENT_CALLBACK_REQUEST);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, ABOUT_TO_SUBMIT_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(STATE)
            .isString()
            .isEqualTo("CaseClosed");

        final JsonNode data = jsonMapper.readTree(response.asString()).path("data");
        assertThat(data.path("caseIssueFinalDecisionFinalDecisionDate").asText()).isEqualTo(LocalDate.now().toString());
        assertThat(data.path("caseIssueFinalDecisionDecisionOutcome").asText()).isEqualTo("Refused");
        assertThat(data.path("caseIssueFinalDecisionDocument").path("documentLink").path("category_id").asText())
            .isEqualTo("TD");

        assertSingleFinalDecisionDocumentSaved(caseData);
    }

    @Test
    public void shouldNotifySelectedPartiesWhenSubmittedEventCallbackIsInvoked() throws Exception {
        final Map<String, Object> caseData = caseData(REQUEST_SUBMITTED_PATH);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, SUBMITTED_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(CONFIRMATION_HEADER)
            .isString()
            .isEqualTo("# Decision notice issued \n## A notification has been sent to: Subject, Respondent");

        final long testCaseRef = caseReference(caseData);
        final List<CorrespondenceEntity> correspondenceEntities = caseCorrespondencesFTDataManager.getCorrespondenceEntities(testCaseRef);
        assertThat(correspondenceEntities).hasSize(2);
        assertThat(correspondenceEntities)
            .extracting(entity -> entity.getReceivingParty().name())
            .containsExactlyInAnyOrder("SUBJECT", "RESPONDENT");

        for (CorrespondenceEntity correspondenceEntity : correspondenceEntities) {
            assertThat(correspondenceEntity.getId()).isNotNull();
            assertThat(correspondenceEntity.getCaseReferenceNumber()).isEqualTo(testCaseRef);
            assertThat(correspondenceEntity.getEventType()).startsWith("FINAL_DECISION_ISSUED_EMAIL");
            assertThat(correspondenceEntity.getSentOn()).isNotNull();
            assertThat(correspondenceEntity.getSentFrom()).isNotNull();
            assertThat(correspondenceEntity.getSentTo()).isNotNull();
            assertThat(correspondenceEntity.getCorrespondenceType()).isEqualTo("Email");
            assertThat(correspondenceEntity.getDocumentUrl()).isNotNull();
            assertThat(correspondenceEntity.getDocumentFilename()).isNotNull();
            assertThat(correspondenceEntity.getDocumentBinaryUrl()).isNotNull();
        }
    }

    @Test
    public void shouldShowFailureBannerWhenNotificationFailsOnSubmitted() throws Exception {
        // The subject prefers post but has no address, so sending the letter fails
        final Map<String, Object> caseData = caseData(REQUEST_SUBMITTED_UNHAPPY_PATH);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, SUBMITTED_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(CONFIRMATION_HEADER)
            .isString()
            .isEqualTo("# Issue decision notification failed \n## Please resend the notification");
    }

    private void assertSingleFinalDecisionDocumentSaved(Map<String, Object> caseData) throws Exception {
        final long testCaseRef = caseReference(caseData);
        final List<DocumentEntity> documentEntities = caseDocumentsFTDataManager.getDocumentEntities(testCaseRef);
        assertThat(documentEntities).hasSize(1);

        final DocumentEntity documentEntity = documentEntities.getFirst();
        assertThat(documentEntity.getId()).isNotNull();
        assertThat(documentEntity.getCaseReferenceNumber()).isEqualTo(testCaseRef);
        assertThat(documentEntity.getDocumentTypeName()).isEqualTo(DocumentType.TRIBUNAL_DIRECTION.name());
        assertThat(documentEntity.getCaseDocumentTypeId()).isEqualTo(FINAL_DECISION_CASE_DOCUMENT_TYPE_ID);
        assertThat(documentEntity.getSavedAt()).isNotNull();
        assertThat(documentEntity.getDocumentUrl()).isNotNull();
        assertThat(documentEntity.getDocumentFilename()).isNotNull();
        assertThat(documentEntity.getDocumentBinaryUrl()).isNotNull();
    }

    private static long caseReference(Map<String, Object> caseData) {
        return Long.parseLong(caseData.get("hyphenatedCaseRef").toString().replace("-", ""));
    }

    private static boolean isAbsentOrNull(JsonNode node) {
        return node.isMissingNode() || node.isNull();
    }
}
