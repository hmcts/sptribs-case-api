package uk.gov.hmcts.sptribs.caseworker.event;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionSelectRecipients;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingFooter;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingMainContent;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingNotice;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingPanelMembers;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingPreviewTemplate;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingResult;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingSelectTemplate;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingUpload;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.caseworker.util.MessageUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;
import uk.gov.hmcts.sptribs.notification.dispatcher.DecisionIssuedNotification;

import java.util.ArrayList;
import java.util.List;

import static java.lang.String.format;
import static uk.gov.hmcts.sptribs.caseworker.util.DecisionNoticeDocumentHelper.persistDecisionDocument;
import static uk.gov.hmcts.sptribs.caseworker.util.DecisionNoticeDocumentHelper.resolveDocumentForPersistence;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING;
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

/**
 * Issues a decision without a hearing. The decision is recorded as the case's final decision
 * (in {@link CaseIssueFinalDecision}) together with whether it was allowed or refused, and the case is closed.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CaseworkerIssueDecisionWithoutHearing implements CCDConfig<CaseData, State, UserRole> {

    private static final CcdPageConfiguration noticePage = new IssueDecisionWithoutHearingNotice();
    private static final CcdPageConfiguration selectTemplatePage = new IssueDecisionWithoutHearingSelectTemplate();
    private static final CcdPageConfiguration mainContentPage = new IssueDecisionWithoutHearingMainContent();
    private static final CcdPageConfiguration panelMembersPage = new IssueDecisionWithoutHearingPanelMembers();
    private static final CcdPageConfiguration previewTemplatePage = new IssueDecisionWithoutHearingPreviewTemplate();
    private static final CcdPageConfiguration uploadPage = new IssueDecisionWithoutHearingUpload();
    private static final CcdPageConfiguration selectRecipientsPage =
        new IssueDecisionSelectRecipients();
    private static final CcdPageConfiguration resultPage = new IssueDecisionWithoutHearingResult();

    private final IssueDecisionWithoutHearingFooter footer;
    private final DecisionIssuedNotification notification;
    private final DocumentsService documentsService;

    @Override
    public void configure(final ConfigBuilder<CaseData, State, UserRole> configBuilder) {
        Event.EventBuilder<CaseData, UserRole, State> eventBuilder =
            configBuilder
                .event(CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING)
                .forStates(Submitted, CaseManagement, ReadyToList, AwaitingHearing)
                .name("Decision: Without a hearing")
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
        noticePage.addTo(pageBuilder);
        selectTemplatePage.addTo(pageBuilder);
        mainContentPage.addTo(pageBuilder);
        panelMembersPage.addTo(pageBuilder);
        footer.addTo(pageBuilder);
        previewTemplatePage.addTo(pageBuilder);
        uploadPage.addTo(pageBuilder);
        selectRecipientsPage.addTo(pageBuilder);
        resultPage.addTo(pageBuilder);
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToStart(CaseDetails<CaseData, State> details) {
        final CaseData caseData = details.getData();

        caseData.getCaseIssueDecisionWithoutHearing().setFooter("");
        caseData.getCaseIssueDecisionWithoutHearing().setMainContent("");

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .build();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmit(CaseDetails<CaseData, State> details,
                                                                       CaseDetails<CaseData, State> beforeDetails) {
        final CaseData caseData = details.getData();
        final CaseIssueDecisionWithoutHearing decision = caseData.getCaseIssueDecisionWithoutHearing();

        final List<String> errors = new ArrayList<>();

        resolveDocumentForPersistence(decision.getDocumentUpload(), decision.getDraft())
            .ifPresent(document ->
                persistDecisionDocument(documentsService, document, details.getId(), CaseDocumentType.DECISION, errors));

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

        if (!CollectionUtils.isEmpty(data.getCicCase().getNotifyPartySubject())) {
            notification.sendToSubject(data, caseNumber);
        }
        if (!CollectionUtils.isEmpty(data.getCicCase().getNotifyPartyRespondent())) {
            notification.sendToRespondent(data, caseNumber);
        }
        if (!CollectionUtils.isEmpty(data.getCicCase().getNotifyPartyRepresentative())) {
            notification.sendToRepresentative(data, caseNumber);
        }
        if (!CollectionUtils.isEmpty(data.getCicCase().getNotifyPartyApplicant())) {
            notification.sendToApplicant(data, caseNumber);
        }
    }
}
