package uk.gov.hmcts.sptribs.caseworker.event;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionSelectRecipients;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingFooter;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingResult;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueFinalDecisionMainContent;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueFinalDecisionNotice;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueFinalDecisionPreviewTemplate;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueFinalDecisionSelectTemplate;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueFinalDecisionUpload;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.caseworker.util.MessageUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.LanguagePreference;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;
import uk.gov.hmcts.sptribs.document.CaseDataDocumentService;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;
import uk.gov.hmcts.sptribs.notification.dispatcher.CaseFinalDecisionIssuedNotification;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.lang.String.format;
import static uk.gov.hmcts.sptribs.caseworker.util.DecisionNoticeDocumentHelper.persistDecisionDocument;
import static uk.gov.hmcts.sptribs.caseworker.util.DecisionNoticeDocumentHelper.resolveDocumentForPersistence;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING;
import static uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil.issueDecisionWithoutHearingShowConditions;
import static uk.gov.hmcts.sptribs.ciccase.model.State.AwaitingHearing;
import static uk.gov.hmcts.sptribs.ciccase.model.State.CaseClosed;
import static uk.gov.hmcts.sptribs.ciccase.model.State.CaseManagement;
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
import static uk.gov.hmcts.sptribs.document.DocumentConstants.FINAL_DECISION_ANNEX_FILE;
import static uk.gov.hmcts.sptribs.document.DocumentConstants.FINAL_DECISION_ANNEX_TEMPLATE_ID;

/**
 * Issues a decision without a hearing. The decision is recorded as the case's final decision
 * (in {@link CaseIssueFinalDecision}) together with whether it was allowed or refused, and the case is closed.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CaseworkerIssueDecisionWithoutHearing implements CCDConfig<CaseData, State, UserRole> {

    private static final DateTimeFormatter FILENAME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final Map<String, String> showConditions = issueDecisionWithoutHearingShowConditions();
    private static final CcdPageConfiguration issueFinalDecisionNotice = new IssueFinalDecisionNotice();
    private static final CcdPageConfiguration issueFinalDecisionSelectTemplate = new IssueFinalDecisionSelectTemplate(showConditions);
    private static final CcdPageConfiguration issueFinalDecisionMainContent = new IssueFinalDecisionMainContent(showConditions);
    private static final CcdPageConfiguration issueFinalDecisionPreviewTemplate = new IssueFinalDecisionPreviewTemplate(showConditions);
    private static final CcdPageConfiguration issueFinalDecisionUpload = new IssueFinalDecisionUpload(showConditions);
    private static final CcdPageConfiguration issueDecisionSelectRecipients =
        new IssueDecisionSelectRecipients();
    private static final CcdPageConfiguration issueDecisionWithoutHearingResult = new IssueDecisionWithoutHearingResult();

    private final IssueDecisionWithoutHearingFooter issueDecisionWithoutHearingFooter;
    private final HttpServletRequest request;
    private final CaseDataDocumentService caseDataDocumentService;
    private final CaseFinalDecisionIssuedNotification caseFinalDecisionIssuedNotification;
    private final Clock clock;
    private final DocumentsService documentsService;

    @Override
    public void configure(final ConfigBuilder<CaseData, State, UserRole> configBuilder) {
        Event.EventBuilder<CaseData, UserRole, State> eventBuilder =
            configBuilder
                .event(CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING)
                .forStates(Submitted, CaseManagement, ReadyToList, AwaitingHearing)
                .name("Decision: Issue w/o hearing")
                .description("Decision: Issue decision without a hearing")
                .showSummary()
                .aboutToStartCallback(this::aboutToStart)
                .aboutToSubmitCallback(this::aboutToSubmit)
                .submittedCallback(this::submitted)
                .grant(CREATE_READ_UPDATE, SUPER_USER,
                    ST_CIC_CASEWORKER, ST_CIC_SENIOR_CASEWORKER, ST_CIC_HEARING_CENTRE_ADMIN,
                    ST_CIC_HEARING_CENTRE_TEAM_LEADER, ST_CIC_SENIOR_JUDGE, ST_CIC_JUDGE, ST_CIC_WA_CONFIG_USER)
                .publishToCamunda();

        final PageBuilder pageBuilder = new PageBuilder(eventBuilder);
        issueFinalDecisionNotice.addTo(pageBuilder);
        issueFinalDecisionSelectTemplate.addTo(pageBuilder);
        issueFinalDecisionMainContent.addTo(pageBuilder);
        // TODO DTSSTCI-1973: panel members page (template route) - requirement to be clarified
        issueDecisionWithoutHearingFooter.addTo(pageBuilder);
        issueFinalDecisionPreviewTemplate.addTo(pageBuilder);
        issueFinalDecisionUpload.addTo(pageBuilder);
        issueDecisionSelectRecipients.addTo(pageBuilder);
        issueDecisionWithoutHearingResult.addTo(pageBuilder);
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToStart(CaseDetails<CaseData, State> details) {
        final CaseData caseData = details.getData();

        caseData.setDecisionSignature("");

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .build();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmit(CaseDetails<CaseData, State> details,
                                                                       CaseDetails<CaseData, State> beforeDetails) {
        final CaseData caseData = details.getData();
        final CaseIssueFinalDecision finalDecision = caseData.getCaseIssueFinalDecision();

        final List<String> errors = new ArrayList<>();

        resolveDocumentForPersistence(finalDecision.getDocument(), finalDecision.getFinalDecisionDraft())
            .ifPresent(document ->
                persistDecisionDocument(documentsService, document, details.getId(), CaseDocumentType.FINAL_DECISION, errors));

        finalDecision.setFinalDecisionDate(LocalDate.now(clock));
        clearWorkflowOnlyFields(caseData);

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .state(CaseClosed)
            .errors(errors)
            .build();
    }

    public SubmittedCallbackResponse submitted(CaseDetails<CaseData, State> details,
                                               CaseDetails<CaseData, State> beforeDetails) {
        final CaseData data = details.getData();

        try {
            // The final decision notification attaches the decision annex, so it must be generated first
            data.getCaseIssueFinalDecision().setFinalDecisionGuidance(getFinalDecisionGuidanceDocument(details.getId()));
            sendNotifications(data.getHyphenatedCaseRef(), data);
        } catch (Exception notificationException) {
            log.error("Issue decision without a hearing notification failed with exception : {}",
                notificationException.getMessage());
            return SubmittedCallbackResponse.builder()
                .confirmationHeader(format("# Issue decision notification failed %n## Please resend the notification"))
                .build();
        }

        return SubmittedCallbackResponse.builder()
            .confirmationHeader(format("# Decision notice issued %n## %s",
                MessageUtil.generateSimpleMessage(data.getCicCase())))
            .build();
    }

    private void sendNotifications(String caseNumber, CaseData data) {
        final CicCase cicCase = data.getCicCase();

        if (!CollectionUtils.isEmpty(cicCase.getNotifyPartySubject())) {
            caseFinalDecisionIssuedNotification.sendToSubject(data, caseNumber);
        }
        if (!CollectionUtils.isEmpty(cicCase.getNotifyPartyRespondent())) {
            caseFinalDecisionIssuedNotification.sendToRespondent(data, caseNumber);
        }
        if (!CollectionUtils.isEmpty(cicCase.getNotifyPartyRepresentative())) {
            caseFinalDecisionIssuedNotification.sendToRepresentative(data, caseNumber);
        }
        if (!CollectionUtils.isEmpty(cicCase.getNotifyPartyApplicant())) {
            caseFinalDecisionIssuedNotification.sendToApplicant(data, caseNumber);
        }
    }

    private Document getFinalDecisionGuidanceDocument(Long caseId) {
        final String filename = FINAL_DECISION_ANNEX_FILE + LocalDateTime.now().format(FILENAME_FORMATTER);

        return caseDataDocumentService.renderDocument(
            new HashMap<>(),
            caseId,
            FINAL_DECISION_ANNEX_TEMPLATE_ID,
            LanguagePreference.ENGLISH,
            filename,
            request
        );
    }

    /**
     * Clears the drafting inputs used only while the event is in progress.
     * The final decision record, its outcome and the notifyParty* selections are kept.
     */
    private void clearWorkflowOnlyFields(CaseData caseData) {
        caseData.setDecisionMainContent(null);
        caseData.setDecisionSignature(null);
    }
}
