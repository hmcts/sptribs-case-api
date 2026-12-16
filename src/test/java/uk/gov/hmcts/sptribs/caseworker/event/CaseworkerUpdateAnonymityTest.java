package uk.gov.hmcts.sptribs.caseworker.event;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.type.FlagDetail;
import uk.gov.hmcts.ccd.sdk.type.Flags;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.caseworker.event.page.ApplyAnonymity;
import uk.gov.hmcts.sptribs.caseworker.util.CaseFlagsUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.service.AnonymisationService;
import uk.gov.hmcts.sptribs.notification.dispatcher.AnonymityAppliedNotification;
import uk.gov.hmcts.sptribs.notification.dispatcher.NotificationDispatcher;
import uk.gov.hmcts.sptribs.notification.model.NotificationContext;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_UPDATE_ANONYMITY;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.createCaseDataConfigBuilder;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.getEventsFrom;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.REPRESENTATIVE;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SUBJECT;

@ExtendWith(MockitoExtension.class)
class CaseworkerUpdateAnonymityTest {

    private CaseworkerUpdateAnonymity caseworkerUpdateAnonymity;

    @Mock
    private AnonymityAppliedNotification anonymityAppliedNotification;

    @Mock
    private NotificationDispatcher notificationDispatcher;

    @Mock
    private NotificationContext notificationContext;

    @Mock
    private AnonymisationService anonymisationService;

    @BeforeEach
    void setUp() {
        ApplyAnonymity applyAnonymity = new ApplyAnonymity(anonymisationService);
        caseworkerUpdateAnonymity = new CaseworkerUpdateAnonymity(
            applyAnonymity, anonymityAppliedNotification, anonymisationService, notificationDispatcher);
    }

    @Test
    void shouldAddConfigurationToConfigBuilder() {

        final ConfigBuilderImpl<CaseData, State, UserRole> configBuilder = createCaseDataConfigBuilder();
        caseworkerUpdateAnonymity.configure(configBuilder);

        assertThat(getEventsFrom(configBuilder).values())
                .extracting(Event::getId)
                .contains(CASEWORKER_UPDATE_ANONYMITY);
        assertThat(getEventsFrom(configBuilder).values())
                .extracting(Event::getName)
                .contains("Update Anonymity");
    }

    @Test
    void shouldSuccessfullyUpdateAnonymityWithYesAndNoExistingFlag() {
        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        CaseData caseData = CaseData.builder().build();
        CicCase cicCase = CicCase.builder()
            .anonymiseYesOrNo(YesOrNo.YES)
            .partiesCIC(Collections.emptySet())
            .build();
        caseData.setCicCase(cicCase);
        caseDetails.setData(caseData);

        doAnswer(invocation -> {
            caseData.getCicCase().setAnonymityAlreadyApplied(YesOrNo.YES);
            caseData.getCicCase().setAnonymisedAppellantName("AA");
            caseData.getCicCase().setAnonymisationDate(LocalDate.now());
            return null;
        }).when(anonymisationService).applyAnonymitySelection(any(), any(), anyBoolean());

        var response = caseworkerUpdateAnonymity.aboutToSubmit(caseDetails,
            CaseDetails.<CaseData, State>builder().build());

        assertThat(response.getData().getCicCase().getAnonymiseYesOrNo()).isEqualTo(YesOrNo.YES);
        assertThat(response.getData().getCicCase().getAnonymityAlreadyApplied()).isEqualTo(YesOrNo.YES);
        assertThat(response.getData().getCicCase().getAnonymisedAppellantName()).isEqualTo("AA");
        assertThat(response.getData().getCicCase().getAnonymisationDate()).isNotNull();

        assertThat(response.getData().getCaseFlags()).isNotNull();
        assertThat(response.getData().getCaseFlags().getDetails()).hasSize(1);
        assertThat(response.getData().getCaseFlags().getDetails().get(0).getValue().getStatus())
            .isEqualTo("Active");
        assertThat(response.getData().getCaseFlags().getDetails().get(0).getValue().getFlagCode())
            .isEqualTo(CaseFlagsUtil.ANONYMITY_FLAG_CODE);
    }

    @Test
    void shouldSuccessfullyUpdateAnonymityWithYesAndExistingFlag() {
        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        CaseData caseData = CaseData.builder().build();
        CicCase cicCase = CicCase.builder()
            .anonymiseYesOrNo(YesOrNo.YES)
            .partiesCIC(Collections.emptySet())
            .build();
        caseData.setCicCase(cicCase);

        ListValue<FlagDetail> existingFlag = ListValue.<FlagDetail>builder()
            .id("existing-id")
            .value(FlagDetail.builder()
                .flagCode(CaseFlagsUtil.ANONYMITY_FLAG_CODE)
                .status("Inactive")
                .dateTimeCreated(LocalDateTime.now().minusDays(1))
                .build())
            .build();
        caseData.setCaseFlags(Flags.builder().details(new ArrayList<>(List.of(existingFlag))).build());
        caseDetails.setData(caseData);

        var response = caseworkerUpdateAnonymity.aboutToSubmit(caseDetails,
            CaseDetails.<CaseData, State>builder().data(caseData).build());

        assertThat(response.getData().getCicCase().getAnonymiseYesOrNo()).isEqualTo(YesOrNo.YES);
        assertThat(response.getData().getCaseFlags().getDetails()).hasSize(1);
        assertThat(response.getData().getCaseFlags().getDetails().get(0).getId()).isEqualTo("existing-id");
        assertThat(response.getData().getCaseFlags().getDetails().get(0).getValue().getStatus()).isEqualTo("Active");
    }

    @Test
    void shouldSendAnonymityNotificationWhenAnonymityIsNewlyApplied() {
        CaseData caseDataAfter = CaseData.builder()
            .hyphenatedCaseRef("1234-5678-9012-3456")
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.YES)
                .anonymisedAppellantName("AAC")
                .build())
            .build();

        CaseData caseDataBefore = CaseData.builder()
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.NO)
                .anonymityAlreadyApplied(YesOrNo.NO)
                .anonymisedAppellantName(null)
                .build())
            .build();

        CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setData(caseDataAfter);
        CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();
        beforeDetails.setData(caseDataBefore);

        caseworkerUpdateAnonymity.submitted(details, beforeDetails);

        verify(notificationDispatcher, times(1))
            .sendToCorrespondenceParties(any(NotificationContext.class));
    }

    @Test
    void shouldSuccessfullySendNotificationsOnSubmitted() {
        CaseData caseDataAfter = CaseData.builder()
            .hyphenatedCaseRef("1234-5678-9012-3456")
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.YES)
                .anonymisedAppellantName("AAC")
                .build())
            .build();

        CaseData caseDataBefore = CaseData.builder()
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.NO)
                .anonymityAlreadyApplied(YesOrNo.NO)
                .anonymisedAppellantName(null)
                .build())
            .build();

        CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setData(caseDataAfter);
        CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();
        beforeDetails.setData(caseDataBefore);

        doAnswer(invocation -> {
            NotificationContext context = invocation.getArgument(0);
            if (context.getNotification() == anonymityAppliedNotification) {
                context.getSent().add(REPRESENTATIVE);
            }
            return null;
        }).when(notificationDispatcher).sendToCorrespondenceParties(any(NotificationContext.class));

        SubmittedCallbackResponse response = caseworkerUpdateAnonymity.submitted(details, beforeDetails);

        //Then
        assertThat(response.getConfirmationHeader())
            .isEqualTo("""
                # Anonymity update notification sent. \
                \n## A notification has been sent to: Representative\
                """);
    }

    @Test
    void shouldShowErrorMessageOnSubmittedIfNotificationFails() {
        CaseData caseDataAfter = CaseData.builder()
            .hyphenatedCaseRef("1234-5678-9012-3456")
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.YES)
                .anonymisedAppellantName("AAC")
                .build())
            .build();

        CaseData caseDataBefore = CaseData.builder()
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.NO)
                .anonymityAlreadyApplied(YesOrNo.NO)
                .anonymisedAppellantName(null)
                .build())
            .build();

        CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setData(caseDataAfter);
        CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();
        beforeDetails.setData(caseDataBefore);

        doAnswer(invocation -> {
            NotificationContext context = invocation.getArgument(0);
            if (context.getNotification() == anonymityAppliedNotification) {
                context.getErrors().add(REPRESENTATIVE);
            }
            return null;
        }).when(notificationDispatcher).sendToCorrespondenceParties(any(NotificationContext.class));

        SubmittedCallbackResponse response = caseworkerUpdateAnonymity.submitted(details, beforeDetails);

        //Then
        assertThat(response.getConfirmationHeader())
            .isEqualTo("""
                # Send anonymity notification failed \
                \n## A notification could not be sent to: Representative \
                \n## Please resend the notification.""");
    }

    @Test
    void shouldShowPartialSentErrorMessageOnSubmittedIfSomeNotificationsFail() {
        CaseData caseDataAfter = CaseData.builder()
            .hyphenatedCaseRef("1234-5678-9012-3456")
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.YES)
                .anonymisedAppellantName("AAC")
                .build())
            .build();

        CaseData caseDataBefore = CaseData.builder()
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.NO)
                .anonymityAlreadyApplied(YesOrNo.NO)
                .anonymisedAppellantName(null)
                .build())
            .build();

        CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setData(caseDataAfter);
        CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();
        beforeDetails.setData(caseDataBefore);

        doAnswer(invocation -> {
            NotificationContext context = invocation.getArgument(0);
            if (context.getNotification() == anonymityAppliedNotification) {
                context.getErrors().add(REPRESENTATIVE);
                context.getSent().add(SUBJECT);
            }
            return null;
        }).when(notificationDispatcher).sendToCorrespondenceParties(any(NotificationContext.class));

        SubmittedCallbackResponse response = caseworkerUpdateAnonymity.submitted(details, beforeDetails);

        //Then
        assertThat(response.getConfirmationHeader())
            .isEqualTo("""
                # Anonymity update notification sent.\
                \n## A notification has been sent to: Subject\
                \n## A notification could not be sent to: Representative\
                \n## Please resend the notification.""");
    }

    @Test
    void shouldNotSendAnonymityNotificationWhenAlreadyAppliedBefore() {
        CaseData caseDataAfter = CaseData.builder()
            .hyphenatedCaseRef("1234-5678-9012-3456")
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.YES)
                .anonymisedAppellantName("AAC")
                .build())
            .build();

        CaseData caseDataBefore = CaseData.builder()
            .cicCase(CicCase.builder()
                .anonymiseYesOrNo(YesOrNo.YES)
                .anonymityAlreadyApplied(YesOrNo.YES)
                .anonymisedAppellantName("AAC")
                .build())
            .build();

        CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setData(caseDataAfter);
        CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();
        beforeDetails.setData(caseDataBefore);

        caseworkerUpdateAnonymity.submitted(details, beforeDetails);

        verify(notificationDispatcher, times(0))
            .sendToCorrespondenceParties(notificationContext);
    }

    @Test
    void shouldSuccessfullyUpdateAnonymityWithNoAndExistingFlag() {
        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        CaseData caseData = CaseData.builder().build();
        CicCase cicCase = CicCase.builder()
            .anonymiseYesOrNo(YesOrNo.NO)
            .partiesCIC(Collections.emptySet())
            .build();
        caseData.setCicCase(cicCase);

        ListValue<FlagDetail> existingFlag = ListValue.<FlagDetail>builder()
            .id("existing-id")
            .value(FlagDetail.builder()
                .flagCode(CaseFlagsUtil.ANONYMITY_FLAG_CODE)
                .status("Active")
                .dateTimeCreated(LocalDateTime.now().minusDays(1))
                .build())
            .build();
        caseData.setCaseFlags(Flags.builder().details(new ArrayList<>(List.of(existingFlag))).build());
        caseDetails.setData(caseData);

        doAnswer(invocation -> {
            caseData.getCicCase().setAnonymityAlreadyApplied(YesOrNo.NO);
            return null;
        }).when(anonymisationService).applyAnonymitySelection(any(), any(), anyBoolean());

        var response = caseworkerUpdateAnonymity.aboutToSubmit(caseDetails,
            CaseDetails.<CaseData, State>builder().data(caseData).build());

        assertThat(response.getData().getCicCase().getAnonymiseYesOrNo()).isEqualTo(YesOrNo.NO);
        assertThat(response.getData().getCicCase().getAnonymityAlreadyApplied()).isEqualTo(YesOrNo.NO);
        assertThat(response.getData().getCicCase().getAnonymisationDate()).isNull();

        assertThat(response.getData().getCaseFlags().getDetails()).hasSize(1);
        assertThat(response.getData().getCaseFlags().getDetails().get(0).getId()).isEqualTo("existing-id");
        assertThat(response.getData().getCaseFlags().getDetails().get(0).getValue().getStatus()).isEqualTo("Inactive");
    }
}
