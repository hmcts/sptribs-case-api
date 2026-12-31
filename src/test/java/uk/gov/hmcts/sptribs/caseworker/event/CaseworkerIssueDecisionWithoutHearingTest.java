package uk.gov.hmcts.sptribs.caseworker.event;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.caseworker.event.page.IssueDecisionWithoutHearingFooter;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.caseworker.model.NoticeOption;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionResultWithoutHearing;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.RespondentCIC;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.SubjectCIC;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.ciccase.model.access.Permissions;
import uk.gov.hmcts.sptribs.document.CaseDataDocumentService;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;
import uk.gov.hmcts.sptribs.notification.dispatcher.DecisionIssuedNotification;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.createCaseDataConfigBuilder;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.getEventsFrom;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID_HYPHENATED;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;
import static uk.gov.hmcts.sptribs.testutil.TestEventConstants.CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING;

@ExtendWith(MockitoExtension.class)
class CaseworkerIssueDecisionWithoutHearingTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 5, 15);

    @Mock
    private IssueDecisionWithoutHearingFooter issueDecisionWithoutHearingFooter;

    @Mock
    private HttpServletRequest request;

    @Mock
    private CaseDataDocumentService caseDataDocumentService;

    @Mock
    private DecisionIssuedNotification decisionIssuedNotification;

    @Mock
    private DocumentsService documentsService;

    private CaseworkerIssueDecisionWithoutHearing event;

    @BeforeEach
    void setUp() {
        final Clock fixedClock = Clock.fixed(TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        event = new CaseworkerIssueDecisionWithoutHearing(
            issueDecisionWithoutHearingFooter,
            decisionIssuedNotification,
            documentsService
        );
    }

    @Test
    void shouldConfigureEvent() {
        final ConfigBuilderImpl<CaseData, State, UserRole> configBuilder = createCaseDataConfigBuilder();

        event.configure(configBuilder);

        final Event<CaseData, UserRole, State> configuredEvent =
            getEventsFrom(configBuilder).get(CASEWORKER_ISSUE_DECISION_WITHOUT_HEARING);

        assertThat(configuredEvent).isNotNull();
        assertThat(configuredEvent.getName()).isEqualTo("Decision: Without a hearing");
        assertThat(configuredEvent.getPreState())
            .containsExactlyInAnyOrder(Submitted, CaseManagement, ReadyToList, AwaitingHearing);
        assertThat(configuredEvent.isPublishToCamunda()).isTrue();
        assertThat(configuredEvent.isShowSummary()).isTrue();
        assertThat(configuredEvent.getGrants().keySet()).containsExactlyInAnyOrder(
            SUPER_USER, ST_CIC_CASEWORKER, ST_CIC_SENIOR_CASEWORKER, ST_CIC_HEARING_CENTRE_ADMIN,
            ST_CIC_HEARING_CENTRE_TEAM_LEADER, ST_CIC_SENIOR_JUDGE, ST_CIC_JUDGE, ST_CIC_WA_CONFIG_USER);
        assertThat(configuredEvent.getGrants().get(ST_CIC_WA_CONFIG_USER)).isEqualTo(Permissions.CREATE_READ_UPDATE);
    }

    @Test
    void shouldResetSignatureOnAboutToStart() {
        final CaseDetails<CaseData, State> details = detailsWith(new CaseIssueDecisionWithoutHearing());
        final CaseData caseData = caseData();
        caseData.getCaseIssueDecisionWithoutHearing().setFooter("Old signature");
        details.setData(caseData);

        final AboutToStartOrSubmitResponse<CaseData, State> response = event.aboutToStart(details);

        assertThat(response.getData().getCaseIssueDecisionWithoutHearing().getFooter()).isEmpty();
    }

    @Test
    void shouldPersistTemplateDocumentAsDecisionAndCloseCase() {
        final Document draft = Document.builder().url("url").binaryUrl("url").filename("decision.pdf").build();
        final CaseIssueDecisionWithoutHearing decision = CaseIssueDecisionWithoutHearing.builder()
            .noticeOption(NoticeOption.CREATE_FROM_TEMPLATE)
            .template(DecisionTemplate.ELIGIBILITY)
            .draft(draft)
            .outcome(DecisionResultWithoutHearing.ALLOWED)
            .build();
        final CaseDetails<CaseData, State> details = detailsWith(decision);

        final AboutToStartOrSubmitResponse<CaseData, State> response = event.aboutToSubmit(details, details);

        verify(documentsService).buildAndSaveNewDocumentEntity(
            draft, TEST_CASE_ID, DocumentType.TRIBUNAL_DIRECTION, CaseDocumentType.DECISION);
        assertThat(response.getState()).isEqualTo(CaseClosed);
        assertThat(response.getErrors()).isEmpty();

        // And the decision details are kept
        final CaseIssueDecisionWithoutHearing result = response.getData().getCaseIssueDecisionWithoutHearing();
        assertThat(result.getOutcome()).isEqualTo(DecisionResultWithoutHearing.ALLOWED);
        assertThat(result.getDraft()).isEqualTo(draft);
        assertThat(result.getNoticeOption()).isEqualTo(NoticeOption.CREATE_FROM_TEMPLATE);
        assertThat(result.getTemplate()).isEqualTo(DecisionTemplate.ELIGIBILITY);
    }

    @Test
    void shouldPersistUploadedDocumentAsDecisionAndCloseCase() {
        final Document uploadedLink = Document.builder().url("url").binaryUrl("url").filename("uploaded.pdf").build();
        final CaseIssueDecisionWithoutHearing decision = CaseIssueDecisionWithoutHearing.builder()
            .noticeOption(NoticeOption.UPLOAD_FROM_COMPUTER)
            .documentUpload(OrderDecisionUploadCICDocument.builder().documentLink(uploadedLink).build())
            .outcome(DecisionResultWithoutHearing.REFUSED)
            .build();
        final CaseDetails<CaseData, State> details = detailsWith(decision);

        final AboutToStartOrSubmitResponse<CaseData, State> response = event.aboutToSubmit(details, details);

        verify(documentsService).buildAndSaveNewDocumentEntity(
            uploadedLink, TEST_CASE_ID, DocumentType.TRIBUNAL_DIRECTION, CaseDocumentType.DECISION);
        assertThat(uploadedLink.getCategoryId()).isEqualTo(DocumentType.TRIBUNAL_DIRECTION.getCategory());
        assertThat(response.getState()).isEqualTo(CaseClosed);
        assertThat(response.getData().getCaseIssueDecisionWithoutHearing().getOutcome())
            .isEqualTo(DecisionResultWithoutHearing.REFUSED);
    }

    @Test
    void shouldNotPersistWhenThereIsNoDocument() {
        final CaseDetails<CaseData, State> details = detailsWith(new CaseIssueDecisionWithoutHearing());

        final AboutToStartOrSubmitResponse<CaseData, State> response = event.aboutToSubmit(details, details);

        verifyNoInteractions(documentsService);
        assertThat(response.getState()).isEqualTo(CaseClosed);
    }

    @Test
    void shouldNotifySelectedPartiesOnSubmitted() {
        final CaseDetails<CaseData, State> details = detailsWith(new CaseIssueDecisionWithoutHearing());
        final CaseData caseData = details.getData();
        caseData.setCicCase(CicCase.builder()
            .notifyPartySubject(Set.of(SubjectCIC.SUBJECT))
            .notifyPartyRespondent(Set.of(RespondentCIC.RESPONDENT))
            .build());

        final SubmittedCallbackResponse response = event.submitted(details, details);

        verify(decisionIssuedNotification).sendToSubject(caseData, TEST_CASE_ID_HYPHENATED);
        verify(decisionIssuedNotification).sendToRespondent(caseData, TEST_CASE_ID_HYPHENATED);
        verify(decisionIssuedNotification, never()).sendToRepresentative((CaseData) any(), any());
        verify(decisionIssuedNotification, never()).sendToApplicant(any(), any());
        assertThat(response.getConfirmationHeader())
            .isEqualTo("# Decision notice issued \n## A notification has been sent to: Subject, Respondent");
    }

    @Test
    void shouldShowFailureBannerWhenNotificationFails() {
        final CaseDetails<CaseData, State> details = detailsWith(new CaseIssueDecisionWithoutHearing());
        final CaseData caseData = details.getData();
        caseData.setCicCase(CicCase.builder().notifyPartySubject(Set.of(SubjectCIC.SUBJECT)).build());
        doThrow(new RuntimeException("boom"))
            .when(decisionIssuedNotification).sendToSubject(caseData, TEST_CASE_ID_HYPHENATED);

        final SubmittedCallbackResponse response = event.submitted(details, details);

        assertThat(response.getConfirmationHeader())
            .isEqualTo("# Issue decision notification failed \n## Please resend the notification");
    }

    private CaseDetails<CaseData, State> detailsWith(CaseIssueDecisionWithoutHearing decision) {
        final CaseData caseData = caseData();
        caseData.setCaseIssueDecisionWithoutHearing(decision);
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        final CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setId(TEST_CASE_ID);
        details.setData(caseData);
        return details;
    }
}
