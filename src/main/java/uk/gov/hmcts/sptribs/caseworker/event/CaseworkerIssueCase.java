package uk.gov.hmcts.sptribs.caseworker.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.DynamicMultiSelectList;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.bankholidays.service.BankHolidayService;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueCaseNotifyParties;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueCaseReview;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueCaseSelectDocument;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssue;
import uk.gov.hmcts.sptribs.caseworker.util.DocumentListUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;
import uk.gov.hmcts.sptribs.notification.dispatcher.CaseIssuedNotification;
import uk.gov.hmcts.sptribs.notification.dispatcher.NotificationDispatcher;
import uk.gov.hmcts.sptribs.notification.model.NotificationContext;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Set;

import static java.lang.String.format;
import static org.springframework.util.CollectionUtils.isEmpty;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_ISSUE_CASE;
import static uk.gov.hmcts.sptribs.caseworker.util.IssueCaseReviewUtil.clearReviewDocuments;
import static uk.gov.hmcts.sptribs.caseworker.util.MessageUtil.generateCombinedNotificationMessageFromSentAndErrorLists;
import static uk.gov.hmcts.sptribs.caseworker.util.MessageUtil.generateSimpleErrorMessage;
import static uk.gov.hmcts.sptribs.caseworker.util.MessageUtil.generateSimpleMessageFromSentList;
import static uk.gov.hmcts.sptribs.ciccase.model.State.CaseManagement;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_TEAM_LEADER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_WA_CONFIG_USER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.SUPER_USER;
import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;

@Component
@Slf4j
public class CaseworkerIssueCase implements CCDConfig<CaseData, State, UserRole> {

    private static final int ALLOWED_RESPONSE_TIME_DAYS = 42;

    private final CaseIssuedNotification caseIssuedNotification;

    private final BankHolidayService bankHolidayService;

    private final NotificationDispatcher notificationDispatcher;

    @Value("${bank-holidays.api.url}")
    private final String bankHolidayUrl;

    @Value("${case-api.url}")
    private final String baseUrl;

    private static final CcdPageConfiguration issueCaseNotifyParties = new IssueCaseNotifyParties();
    private static final CcdPageConfiguration issueCaseSelectDocument = new IssueCaseSelectDocument();
    private static final CcdPageConfiguration issueCaseReview = new IssueCaseReview();

    public CaseworkerIssueCase(
            CaseIssuedNotification caseIssuedNotification,
            NotificationDispatcher notificationDispatcher,
            BankHolidayService bankHolidayService,
            @Value("${bank-holidays.api.url}") String bankHolidayUrl,
            @Value("${case-api.url}") String baseUrl
    ) {
        this.bankHolidayService = bankHolidayService;
        this.caseIssuedNotification = caseIssuedNotification;
        this.notificationDispatcher = notificationDispatcher;
        this.bankHolidayUrl = bankHolidayUrl;
        this.baseUrl = baseUrl;
    }

    @Override
    public void configure(final ConfigBuilder<CaseData, State, UserRole> configBuilder) {
        Event.EventBuilder<CaseData, UserRole, State> eventBuilder =
            configBuilder
                .event(CASEWORKER_ISSUE_CASE)
                .forStates(CaseManagement)
                .name("Case: Issue to respondent")
                .description("Case: Issue to respondent")
                .showSummary(false)
                .endButtonLabel("Confirm and send")
                .aboutToStartCallback(this::aboutToStart)
                .aboutToSubmitCallback(this::aboutToSubmit)
                .submittedCallback(this::submitted)
                .grant(CREATE_READ_UPDATE, SUPER_USER,
                    ST_CIC_CASEWORKER, ST_CIC_SENIOR_CASEWORKER, ST_CIC_HEARING_CENTRE_ADMIN,
                    ST_CIC_HEARING_CENTRE_TEAM_LEADER, ST_CIC_SENIOR_JUDGE, ST_CIC_WA_CONFIG_USER)
                .grantHistoryOnly(ST_CIC_JUDGE)
                .publishToCamunda();

        PageBuilder pageBuilder = new PageBuilder(eventBuilder);
        issueCaseSelectDocument.addTo(pageBuilder);
        issueCaseNotifyParties.addTo(pageBuilder);
        issueCaseReview.addTo(pageBuilder);
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToStart(CaseDetails<CaseData, State> details) {
        final CaseData caseData = details.getData();

        DynamicMultiSelectList documentList = DocumentListUtil.prepareDocumentList(caseData, baseUrl);
        if (caseData.getCaseIssue() == null) {
            caseData.setCaseIssue(new CaseIssue());
        }
        caseData.getCaseIssue().setDocumentList(documentList);
        clearReviewDocuments(caseData.getCaseIssue());
        caseData.getCaseIssue().setReviewSelectedParties(null);

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .build();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmit(final CaseDetails<CaseData, State> details,
                                                                       final CaseDetails<CaseData, State> beforeDetails) {
        final CaseData caseData = details.getData();
        final CicCase cicCase = caseData.getCicCase();

        DocumentListUtil.initialiseMissingCaseIssueDocumentSelection(caseData);
        clearReviewDocuments(caseData.getCaseIssue());
        caseData.getCaseIssue().setReviewSelectedParties(null);

        Set<LocalDate> bankHolidays = bankHolidayService
            .getScottishBankHolidays(bankHolidayUrl)
            .getDates();
        LocalDate dueDate = LocalDate.now().plusDays(ALLOWED_RESPONSE_TIME_DAYS);
        LocalDate verifiedDueDate = isWorkingDay(dueDate, bankHolidays) ? dueDate : getNextWorkingDay(dueDate, bankHolidays);
        cicCase.setRespondentBundleDueDate(verifiedDueDate);

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .state(details.getState())
            .build();
    }

    public SubmittedCallbackResponse submitted(CaseDetails<CaseData, State> details,
                                               CaseDetails<CaseData, State> beforeDetails) {

        final CaseData caseData = details.getData();
        final String caseReference = caseData.getHyphenatedCaseRef();

        NotificationContext notificationContext = NotificationContext.forNotification(
            caseData,
            caseReference,
            caseIssuedNotification);

        notificationDispatcher.sendToCorrespondenceParties(notificationContext);

        if (isEmpty(notificationContext.getErrors())) {
            return SubmittedCallbackResponse.builder()
                .confirmationHeader(format("# Case issued %n##  This case has now been issued. %n## %s",
                    generateSimpleMessageFromSentList(notificationContext.getSent())))
                .build();
        }
        if (!isEmpty(notificationContext.getErrors()) && !isEmpty(notificationContext.getSent())) {
            return SubmittedCallbackResponse.builder()
                .confirmationHeader(generateCombinedNotificationMessageFromSentAndErrorLists(notificationContext.getSent(),
                    notificationContext.getErrors(), "Case issued.")
                )
                .build();
        } else {
            return SubmittedCallbackResponse.builder()
                .confirmationHeader(
                    format("# Issue case notification failed %n## %s %n## Please resend the notification.",
                        generateSimpleErrorMessage(notificationContext.getErrors()))
                )
                .build();
        }
    }

    public LocalDate getNextWorkingDay(LocalDate date, Set<LocalDate> bankHolidays) {
        LocalDate updatedDate = date.plusDays(1);
        return isWorkingDay(updatedDate,bankHolidays) ? updatedDate : getNextWorkingDay(updatedDate, bankHolidays);
    }

    public boolean isWorkingDay(LocalDate date, Set<LocalDate> bankHolidays) {
        return !isWeekend(date) && !bankHolidays.contains(date);
    }

    private boolean isWeekend(LocalDate date) {
        return date.getDayOfWeek() == DayOfWeek.SATURDAY
                || date.getDayOfWeek() == DayOfWeek.SUNDAY;
    }
}
