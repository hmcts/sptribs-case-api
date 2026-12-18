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
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ISSUE_DECISION_SELECT_RECIPIENTS_MID_EVENT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SUBMITTED_URL;
import static uk.gov.hmcts.sptribs.testutil.TestResourceUtil.expectedResponse;

@SpringBootTest
public class CaseworkerIssueDecisionWithoutHearingFT extends FunctionalTestSuite {
    private static final String FOOTER_MID_EVENT_URL = "callbacks/mid-event?page=issueDecisionWHFooter";
    private static final String UPLOAD_MID_EVENT_URL = "callbacks/mid-event?page=issueDecisionWHUpload";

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

    private static final String WITHOUT_HEARING_FOOTER = "$.data.caseIssueDecisionWithoutHearingFooter";
    private static final String WITHOUT_HEARING_MAIN_CONTENT = "$.data.caseIssueDecisionWithoutHearingMainContent";
    private static final String STATE = "$.state";
    private static final String CONFIRMATION_HEADER = "$.confirmation_header";
    private static final long DECISION_CASE_DOCUMENT_TYPE_ID = 5L;

    private final ObjectMapper jsonMapper = new ObjectMapper();

    @Test
    public void shouldClearWithoutHearingFieldsWhenAboutToStartCallbackIsInvoked() throws Exception {
        final Map<String, Object> caseData = caseData(REQUEST_ABOUT_TO_START);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, ABOUT_TO_START_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(WITHOUT_HEARING_FOOTER)
            .isString()
            .isEmpty();
        assertThatJson(response.asString())
            .inPath(WITHOUT_HEARING_MAIN_CONTENT)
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
            triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, ISSUE_DECISION_SELECT_RECIPIENTS_MID_EVENT_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(ERRORS)
            .isArray()
            .containsExactly(SELECT_AT_LEAST_ONE_ERROR_MESSAGE);
    }

    @Test
    public void shouldCloseCaseAndSaveDecisionDocumentWhenAboutToSubmitIsInvokedForDocumentCreatedFromTemplate()
        throws Exception {
        final Map<String, Object> caseData = caseData(CALLBACK_REQUEST);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, ABOUT_TO_SUBMIT_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(STATE)
            .isString()
            .isEqualTo("CaseClosed");

        final JsonNode data = jsonMapper.readTree(response.asString()).path("data");
        assertThat(data.path("caseIssueDecisionWithoutHearingOutcome").asText()).isEqualTo("Allowed");
        assertThat(data.path("cicCaseNotifyPartySubject")).hasSize(1);
        assertThat(data.path("cicCaseNotifyPartyRespondent")).hasSize(1);

        assertSingleDecisionDocumentSaved(caseData);
    }

    @Test
    public void shouldCloseCaseAndSaveDecisionDocumentWhenAboutToSubmitIsInvokedForUploadedDocument() throws Exception {
        final Map<String, Object> caseData = caseData(UPLOAD_DOCUMENT_CALLBACK_REQUEST);
        final Response response = triggerCallback(caseData, CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING, ABOUT_TO_SUBMIT_URL, false);

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
            .inPath(STATE)
            .isString()
            .isEqualTo("CaseClosed");

        final JsonNode data = jsonMapper.readTree(response.asString()).path("data");
        assertThat(data.path("caseIssueDecisionWithoutHearingOutcome").asText()).isEqualTo("Refused");
        assertThat(data.path("caseIssueDecisionWithoutHearingDocumentUpload").path("documentLink").path("category_id").asText())
            .isEqualTo("TD");

        assertSingleDecisionDocumentSaved(caseData);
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
        // TODO: DTSSTCI-1974: CaseworkerIssueDecisionWithoutHearing and CaseworkerIssueDecision both have a bug where the receiving party
        //  is not persisted in the correspondence entity. This affects all flows using DecisionIssuedNotification.
        //  There is currently a large refactor of the notification service underway which I'd expect to fix this issue. Therefore, for now
        //  I'm leaving CaseworkerIssueDecisionWithoutHearing to have parity with CaseworkerIssueDecision. Once this issue is resolved,
        //  add a check here that `correspondenceEntities.getReceivingParty()` contains Subject and Respondent in that order.

        for (CorrespondenceEntity correspondenceEntity : correspondenceEntities) {
            assertThat(correspondenceEntity.getId()).isNotNull();
            assertThat(correspondenceEntity.getCaseReferenceNumber()).isEqualTo(testCaseRef);
            assertThat(correspondenceEntity.getEventType()).startsWith("DECISION_ISSUED_EMAIL");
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

    private void assertSingleDecisionDocumentSaved(Map<String, Object> caseData) throws Exception {
        final long testCaseRef = caseReference(caseData);
        final List<DocumentEntity> documentEntities = caseDocumentsFTDataManager.getDocumentEntities(testCaseRef);
        assertThat(documentEntities).hasSize(1);

        final DocumentEntity documentEntity = documentEntities.getFirst();
        assertThat(documentEntity.getId()).isNotNull();
        assertThat(documentEntity.getCaseReferenceNumber()).isEqualTo(testCaseRef);
        assertThat(documentEntity.getDocumentTypeName()).isEqualTo(DocumentType.TRIBUNAL_DIRECTION.name());
        assertThat(documentEntity.getCaseDocumentTypeId()).isEqualTo(DECISION_CASE_DOCUMENT_TYPE_ID);
        assertThat(documentEntity.getSavedAt()).isNotNull();
        assertThat(documentEntity.getDocumentUrl()).isNotNull();
        assertThat(documentEntity.getDocumentFilename()).isNotNull();
        assertThat(documentEntity.getDocumentBinaryUrl()).isNotNull();
    }

    private static long caseReference(Map<String, Object> caseData) {
        return Long.parseLong(caseData.get("hyphenatedCaseRef").toString().replace("-", ""));
    }
}
