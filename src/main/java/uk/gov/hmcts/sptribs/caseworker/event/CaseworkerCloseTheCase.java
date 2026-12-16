package uk.gov.hmcts.sptribs.caseworker.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.DynamicList;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseConcessionDetails;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseConsentOrder;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseReasonSelect;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseRejectionDetails;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseRule27;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseSelectRecipients;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseStrikeOutDetails;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseWarning;
import uk.gov.hmcts.sptribs.caseworker.event.page.CloseCaseWithdrawalDetails;
import uk.gov.hmcts.sptribs.caseworker.model.CloseCase;
import uk.gov.hmcts.sptribs.caseworker.util.MessageUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;
import uk.gov.hmcts.sptribs.document.model.CaseworkerCICDocument;
import uk.gov.hmcts.sptribs.document.model.CaseworkerCICDocumentUpload;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;
import uk.gov.hmcts.sptribs.judicialrefdata.JudicialService;
import uk.gov.hmcts.sptribs.notification.dispatcher.CaseWithdrawnNotification;
import uk.gov.hmcts.sptribs.notification.dispatcher.NotificationDispatcher;
import uk.gov.hmcts.sptribs.notification.model.NotificationContext;

import java.util.ArrayList;
import java.util.List;

import static java.lang.String.format;
import static org.springframework.util.CollectionUtils.isEmpty;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_CLOSE_THE_CASE;
import static uk.gov.hmcts.sptribs.caseworker.util.MessageUtil.generateCombinedNotificationMessageFromSentAndErrorLists;
import static uk.gov.hmcts.sptribs.caseworker.util.MessageUtil.generateSimpleErrorMessage;
import static uk.gov.hmcts.sptribs.ciccase.model.State.CaseClosed;
import static uk.gov.hmcts.sptribs.ciccase.model.State.CaseManagement;
import static uk.gov.hmcts.sptribs.ciccase.model.State.DSS_Submitted;
import static uk.gov.hmcts.sptribs.ciccase.model.State.ReadyToList;
import static uk.gov.hmcts.sptribs.ciccase.model.State.Submitted;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_TEAM_LEADER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_WA_CONFIG_USER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.SUPER_USER;
import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.document.DocumentUtil.convertToCaseworkerCICDocument;
import static uk.gov.hmcts.sptribs.document.DocumentUtil.getAddedDocuments;
import static uk.gov.hmcts.sptribs.document.DocumentUtil.getRemovedDocuments;
import static uk.gov.hmcts.sptribs.document.DocumentUtil.updateUploadedDocumentCategory;
import static uk.gov.hmcts.sptribs.document.DocumentUtil.validateUploadedDocuments;
import static uk.gov.hmcts.sptribs.document.model.CaseDocumentType.DOCUMENT_MANAGEMENT;

@Component
@Slf4j
@RequiredArgsConstructor
public class CaseworkerCloseTheCase implements CCDConfig<CaseData, State, UserRole> {

    private static final CcdPageConfiguration closeCaseWarning = new CloseCaseWarning();
    private static final CcdPageConfiguration closeCaseReasonSelect = new CloseCaseReasonSelect();
    private static final CcdPageConfiguration closeCaseWithdrawalDetails = new CloseCaseWithdrawalDetails();
    private static final CcdPageConfiguration closeCaseRejectionDetails = new CloseCaseRejectionDetails();
    private static final CcdPageConfiguration closeCaseConcessionDetails = new CloseCaseConcessionDetails();
    private static final CcdPageConfiguration closeCaseStrikeOutDetails = new CloseCaseStrikeOutDetails();
    private static final CcdPageConfiguration closeCaseConsentOrder = new CloseCaseConsentOrder();
    private static final CcdPageConfiguration closeCaseRule27 = new CloseCaseRule27();
    private static final CcdPageConfiguration closeCaseSelectRecipients = new CloseCaseSelectRecipients();

    private final JudicialService judicialService;

    private final CaseWithdrawnNotification caseWithdrawnNotification;

    private final NotificationDispatcher notificationDispatcher;

    private final DocumentsService documentsService;

    @Override
    public void configure(final ConfigBuilder<CaseData, State, UserRole> configBuilder) {

        final PageBuilder pageBuilder = closeCase(configBuilder);
        closeCaseWarning.addTo(pageBuilder);
        closeCaseReasonSelect.addTo(pageBuilder);
        closeCaseWithdrawalDetails.addTo(pageBuilder);
        closeCaseRejectionDetails.addTo(pageBuilder);
        closeCaseConcessionDetails.addTo(pageBuilder);
        closeCaseStrikeOutDetails.addTo(pageBuilder);
        closeCaseConsentOrder.addTo(pageBuilder);
        closeCaseRule27.addTo(pageBuilder);
        uploadDocuments(pageBuilder);
        closeCaseSelectRecipients.addTo(pageBuilder);
    }

    public PageBuilder closeCase(final ConfigBuilder<CaseData, State, UserRole> configBuilder) {
        Event.EventBuilder<CaseData, UserRole, State> eventBuilder =
            configBuilder.event(CASEWORKER_CLOSE_THE_CASE)
                .forStates(DSS_Submitted, Submitted, CaseManagement, ReadyToList)
                .name("Case: Close case")
                .description("Close the case")
                .showSummary()
                .aboutToStartCallback(this::aboutToStart)
                .aboutToSubmitCallback(this::aboutToSubmit)
                .submittedCallback(this::submitted)
                .grant(CREATE_READ_UPDATE, SUPER_USER, ST_CIC_CASEWORKER, ST_CIC_SENIOR_CASEWORKER,
                    ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_HEARING_CENTRE_TEAM_LEADER, ST_CIC_SENIOR_JUDGE, ST_CIC_WA_CONFIG_USER)
                .grantHistoryOnly(ST_CIC_JUDGE)
                .publishToCamunda();

        return new PageBuilder(eventBuilder);
    }

    private void uploadDocuments(PageBuilder pageBuilder) {
        String pageNameUpload = "closeCaseUploadDocuments";
        pageBuilder.page(pageNameUpload, this::midEvent)
            .pageLabel("Upload case documents")
            .label("LabelCloseCaseUploadDoc",
                """
                    Please upload copies of any information or evidence that you want to add to this case.
                    <h3>Files should be:</h3>
                    uploaded separately and not in one large file
                    a maximum of 100MB in size (larger files must be split)
                    labelled clearly, e.g. applicant-name-decision-notice.pdf




                    Note: If the remove button is disabled, please refresh the page to remove attachments
                    """)


            .complex(CaseData::getCloseCase)
            .optionalWithLabel(CloseCase::getDocumentsUpload, "File Attachments")
            .done();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> midEvent(CaseDetails<CaseData, State> details,
                                                                  CaseDetails<CaseData, State> detailsBefore) {

        final CaseData data = details.getData();
        final List<ListValue<CaseworkerCICDocumentUpload>> uploadedDocuments = data.getCloseCase().getDocumentsUpload();
        final List<String> errors = validateUploadedDocuments(uploadedDocuments);

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(data)
            .errors(errors)
            .build();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToStart(CaseDetails<CaseData, State> details) {
        final CaseData caseData = details.getData();
        caseData.setCurrentEvent(CASEWORKER_CLOSE_THE_CASE);

        final DynamicList judicialUsersDynamicList = judicialService.getAllUsers(caseData);
        caseData.getCloseCase().setRejectionName(judicialUsersDynamicList);
        caseData.getCloseCase().setStrikeOutName(judicialUsersDynamicList);

        final List<ListValue<CaseworkerCICDocument>> documents = caseData.getCloseCase().getDocuments();
        final List<ListValue<CaseworkerCICDocumentUpload>> uploadedDocuments = convertToCaseworkerCICDocument(documents);
        caseData.getCloseCase().setDocumentsUpload(uploadedDocuments);

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .build();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmit(CaseDetails<CaseData, State> details,
                                                                       CaseDetails<CaseData, State> beforeDetails) {

        final CaseData caseData = details.getData();

        // Manage documents
        List<ListValue<CaseworkerCICDocumentUpload>> uploadedDocuments = caseData.getCloseCase().getDocumentsUpload();
        List<ListValue<CaseworkerCICDocument>> documents = updateUploadedDocumentCategory(uploadedDocuments, false);
        caseData.getCloseCase().setDocuments(documents);
        List<ListValue<CaseworkerCICDocument>> existingDocuments = getExistingDocuments(beforeDetails);
        List<String> errors = new ArrayList<>(documentsService.saveDocuments(
            details.getId(), getAddedDocuments(documents, existingDocuments), DOCUMENT_MANAGEMENT));
        errors.addAll(documentsService.removeDocuments(getRemovedDocuments(existingDocuments, documents)));

        // Set state to reinstate to
        String stateForReinstate = switch (details.getState()) {
            case null -> CaseManagement.name();
            case DSS_Submitted -> DSS_Submitted.name();
            case Submitted -> Submitted.name();
            // When closing a ReadyToList case, it should be reinstated to CaseManagement.
            case CaseManagement, ReadyToList -> CaseManagement.name();
            default -> {
                log.error("Unexpected state when closing case. State: {}, Case: {}", details.getState(), details.getId());
                yield CaseManagement.name();
            }
        };
        caseData.getCloseCase().setStateForReinstate(stateForReinstate);

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .state(CaseClosed)
            .errors(errors)
            .build();
    }

    private List<ListValue<CaseworkerCICDocument>> getExistingDocuments(
        CaseDetails<CaseData, State> beforeDetails
    ) {
        if (beforeDetails == null || beforeDetails.getData() == null
            || beforeDetails.getData().getCloseCase() == null) {
            return List.of();
        }

        return beforeDetails.getData().getCloseCase().getDocuments() == null
            ? List.of()
            : beforeDetails.getData().getCloseCase().getDocuments();
    }

    public SubmittedCallbackResponse submitted(CaseDetails<CaseData, State> details,
                                               CaseDetails<CaseData, State> beforeDetails) {


        final CaseData caseData = details.getData();
        final String caseReference = caseData.getHyphenatedCaseRef();

        NotificationContext notificationContext = NotificationContext.forNotification(
            caseData,
            caseReference,
            caseWithdrawnNotification);

        notificationDispatcher.sendToCorrespondenceParties(notificationContext);

        String message = MessageUtil.generateHeaderFooterMessageFromSentList(
            notificationContext.getSent(),
            "Case closed",
            "Use 'Reinstate case' if this case needs to be reopened in the future."
        );

        if (isEmpty(notificationContext.getErrors())) {
            return SubmittedCallbackResponse.builder()
                .confirmationHeader(message)
                .build();
        }
        if (!isEmpty(notificationContext.getErrors()) && !isEmpty(notificationContext.getSent())) {
            return SubmittedCallbackResponse.builder()
                .confirmationHeader(generateCombinedNotificationMessageFromSentAndErrorLists(notificationContext.getSent(),
                    notificationContext.getErrors(), "Case closed.")
                )
                .build();
        } else {
            return SubmittedCallbackResponse.builder()
                .confirmationHeader(
                    format("# Case close notification failed %n## %s %n## Please resend the notification.",
                        generateSimpleErrorMessage(notificationContext.getErrors()))
                )
                .build();
        }
    }
}
