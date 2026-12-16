package uk.gov.hmcts.sptribs.notification.dispatcher;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import uk.gov.hmcts.ccd.sdk.type.AddressGlobalUK;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecision;
import uk.gov.hmcts.sptribs.caseworker.model.NoticeOption;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType;
import uk.gov.hmcts.sptribs.ciccase.model.NotificationResponse;
import uk.gov.hmcts.sptribs.document.model.CaseworkerCICDocument;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;
import uk.gov.hmcts.sptribs.notification.NotificationHelper;
import uk.gov.hmcts.sptribs.notification.NotificationServiceCIC;
import uk.gov.hmcts.sptribs.notification.TemplateName;
import uk.gov.hmcts.sptribs.notification.model.NotificationRequest;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.common.CommonConstants.DASHBOARD_KEY;
import static uk.gov.hmcts.sptribs.common.CommonConstants.DECISION_NOTICE;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;

@ExtendWith(MockitoExtension.class)
public class DecisionIssuedNotificationTest {

    @Mock
    private NotificationServiceCIC notificationService;

    @Mock
    private NotificationHelper notificationHelper;

    @InjectMocks
    private DecisionIssuedNotification decisionIssuedNotification;

    @Captor
    private ArgumentCaptor<List<CaseworkerCICDocument>> selectedDocumentsCaptor;

    @Captor
    private ArgumentCaptor<Map<String, Object>> templateVarsCaptor;

    @Nested
    class WhenCitizenDashboardDisabled {
        @BeforeEach
        void setUpFlags() {
            ReflectionTestUtils.setField(decisionIssuedNotification, "citizenDashboardEnabled", false);
        }

        @Test
        void shouldNotifySubjectOfDecisionIssuedWithEmailWithUploadedDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setContactPreferenceType(ContactPreferenceType.EMAIL);
            data.getCicCase().setEmail("testrepr@outlook.com");

            final UUID uuid = UUID.randomUUID();
            final OrderDecisionUploadCICDocument document = OrderDecisionUploadCICDocument.builder()
                .documentLink(Document.builder().binaryUrl("http://url/" + uuid).url("http://url/" + uuid).build())
                .documentEmailContent("content")
                .build();
            final CaseIssueDecision caseIssueDecision = CaseIssueDecision.builder()
                .decisionDocument(document)
                .decisionNotice(NoticeOption.UPLOAD_FROM_COMPUTER).build();
            data.setCaseIssueDecision(caseIssueDecision);

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getSubjectCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());

            decisionIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.SUBJECT));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getEmail()),
                eq(true),
                anyMap(),
                templateVarsCaptor.capture(),
                eq(TemplateName.DECISION_ISSUED_EMAIL));
            assertThat(selectedDocumentsCaptor.getValue()).hasSize(1);
            assertThat(selectedDocumentsCaptor.getValue().getFirst().getDocumentLink()).isEqualTo(document.getDocumentLink());

            assertThat(templateVarsCaptor.getValue()).doesNotContainKey(DASHBOARD_KEY);
        }

        @Test
        void shouldNotifySubjectOfDecisionIssuedWithEmailWithNoUploadedDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setContactPreferenceType(ContactPreferenceType.EMAIL);
            data.getCicCase().setEmail("testSubject@outlook.com");

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getSubjectCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());

            decisionIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.SUBJECT));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getEmail()),
                eq(true),
                anyMap(),
                anyMap(),
                eq(TemplateName.DECISION_ISSUED_EMAIL));
            assertThat(selectedDocumentsCaptor.getValue()).isEmpty();
        }

        @Test
        void shouldNotifySubjectOfDecisionIssuedWithPost() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setContactPreferenceType(ContactPreferenceType.POST);
            data.getCicCase().setAddress(AddressGlobalUK.builder()
                .addressLine1("test addr1")
                .addressLine2("test addr2")
                .addressLine3("test addr3")
                .postCode("test postcode")
                .country("test county")
                .postTown("test postTown")
                .build());

            //When
            when(notificationHelper.buildLetterNotificationRequest(anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getSubjectCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());
            doNothing().when(notificationHelper).addAddressTemplateVars(any(AddressGlobalUK.class), anyMap());
            decisionIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendLetter(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()));
            verify(notificationHelper).buildLetterNotificationRequest(
                new HashMap<>(),
                TemplateName.DECISION_ISSUED_POST);
        }

        @Test
        void shouldNotifyRespondentOfDecisionIssuedWithEmailWithUploadDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setRespondentName("respondentName");
            data.getCicCase().setRespondentEmail("testRespodent@outlook.com");
            final UUID uuid = UUID.randomUUID();
            final Document document = Document.builder()
                .filename("test-decision.pdf")
                .binaryUrl("http://url/" + uuid)
                .url("http://url/" + uuid)
                .build();

            final CaseIssueDecision caseIssueDecision = CaseIssueDecision.builder()
                .issueDecisionDraft(document)
                .decisionNotice(NoticeOption.CREATE_FROM_TEMPLATE)
                .build();
            data.setCaseIssueDecision(caseIssueDecision);

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getRespondentCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());
            decisionIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.RESPONDENT));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getRespondentEmail()),
                eq(true),
                anyMap(),
                anyMap(),
                eq(TemplateName.DECISION_ISSUED_EMAIL));
            assertThat(selectedDocumentsCaptor.getValue()).hasSize(1);
        }

        @Test
        void shouldNotifyRespondentOfDecisionIssuedWithEmailWithNoUploadedDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setRespondentEmail("testRespondent@outlook.com");

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getRespondentCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());

            decisionIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.RESPONDENT));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getRespondentEmail()),
                eq(true),
                anyMap(),
                anyMap(),
                eq(TemplateName.DECISION_ISSUED_EMAIL));
            assertThat(selectedDocumentsCaptor.getValue()).isEmpty();
        }


        @Test
        void shouldNotifyRepresentativeOfDecisionIssuedWithEmailWithUploadedDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setRepresentativeFullName("repFullName");
            data.getCicCase().setRepresentativeContactDetailsPreference(ContactPreferenceType.EMAIL);
            data.getCicCase().setRepresentativeEmailAddress("testrepr@outlook.com");

            final UUID uuid = UUID.randomUUID();
            final OrderDecisionUploadCICDocument document = OrderDecisionUploadCICDocument.builder()
                .documentLink(Document.builder().binaryUrl("http://url/" + uuid).url("http://url/" + uuid).build())
                .documentEmailContent("content")
                .build();
            final CaseIssueDecision caseIssueDecision = CaseIssueDecision.builder()
                .decisionDocument(document)
                .decisionNotice(NoticeOption.UPLOAD_FROM_COMPUTER)
                .build();
            data.setCaseIssueDecision(caseIssueDecision);

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getRepresentativeCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());

            decisionIssuedNotification.sendToRepresentative(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.REPRESENTATIVE));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getRepresentativeEmailAddress()),
                eq(true),
                anyMap(),
                anyMap(),
                eq(TemplateName.DECISION_ISSUED_EMAIL));
            assertThat(selectedDocumentsCaptor.getValue()).hasSize(1);
            assertThat(selectedDocumentsCaptor.getValue().getFirst().getDocumentLink()).isEqualTo(document.getDocumentLink());
        }

        @Test
        void shouldNotifyRepresentativeOfDecisionIssuedWithEmailWithNoUploadedDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setRepresentativeFullName("repFullName");
            data.getCicCase().setRepresentativeContactDetailsPreference(ContactPreferenceType.EMAIL);
            data.getCicCase().setRepresentativeEmailAddress("testrepr@outlook.com");

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getRepresentativeCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());

            decisionIssuedNotification.sendToRepresentative(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.REPRESENTATIVE));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getRepresentativeEmailAddress()),
                eq(true),
                anyMap(),
                anyMap(),
                eq(TemplateName.DECISION_ISSUED_EMAIL));
            assertThat(selectedDocumentsCaptor.getValue()).isEmpty();
        }

        @Test
        void shouldNotifyRepresentativeOfDecisionIssuedWithPost() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setRepresentativeFullName("repFullName");
            data.getCicCase().setRepresentativeContactDetailsPreference(ContactPreferenceType.POST);
            data.getCicCase().setRepresentativeAddress(AddressGlobalUK.builder().build());

            //When
            when(notificationHelper.buildLetterNotificationRequest(anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getRepresentativeCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());
            doNothing().when(notificationHelper).addAddressTemplateVars(any(AddressGlobalUK.class), anyMap());
            decisionIssuedNotification.sendToRepresentative(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendLetter(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()));
            verify(notificationHelper).buildLetterNotificationRequest(
                new HashMap<>(),
                TemplateName.DECISION_ISSUED_POST);
        }

        @Test
        void shouldNotifyApplicantOfDecisionIssuedWithEmailWithUploadedDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setContactPreferenceType(ContactPreferenceType.EMAIL);
            data.getCicCase().setApplicantEmailAddress("testApplicant@outlook.com");

            final UUID uuid = UUID.randomUUID();
            final OrderDecisionUploadCICDocument document = OrderDecisionUploadCICDocument.builder()
                .documentLink(Document.builder().binaryUrl("http://url/" + uuid).url("http://url/" + uuid).build())
                .documentEmailContent("content")
                .build();
            final CaseIssueDecision caseIssueDecision = CaseIssueDecision.builder()
                .decisionDocument(document)
                .decisionNotice(NoticeOption.UPLOAD_FROM_COMPUTER).build();
            data.setCaseIssueDecision(caseIssueDecision);

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getApplicantCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());

            decisionIssuedNotification.sendToApplicant(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.APPLICANT));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getApplicantEmailAddress()),
                eq(true),
                anyMap(),
                anyMap(),
                eq(TemplateName.DECISION_ISSUED_EMAIL));
            assertThat(selectedDocumentsCaptor.getValue()).hasSize(1);
            assertThat(selectedDocumentsCaptor.getValue().getFirst().getDocumentLink()).isEqualTo(document.getDocumentLink());
        }

        @Test
        void shouldNotifyApplicantOfDecisionIssuedWithEmailWithNoUploadedDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setContactPreferenceType(ContactPreferenceType.EMAIL);
            data.getCicCase().setApplicantEmailAddress("testApplicant@outlook.com");

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getApplicantCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());

            decisionIssuedNotification.sendToApplicant(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.APPLICANT));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getApplicantEmailAddress()),
                eq(true),
                anyMap(),
                anyMap(),
                eq(TemplateName.DECISION_ISSUED_EMAIL));
            assertThat(selectedDocumentsCaptor.getValue()).isEmpty();
        }

        @Test
        void shouldNotifyApplicantOfDecisionIssuedWithPost() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setContactPreferenceType(ContactPreferenceType.POST);
            data.getCicCase().setApplicantAddress(AddressGlobalUK.builder().build());

            //When
            when(notificationHelper.buildLetterNotificationRequest(anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getApplicantCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());
            doNothing().when(notificationHelper).addAddressTemplateVars(any(AddressGlobalUK.class), anyMap());
            decisionIssuedNotification.sendToApplicant(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendLetter(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()));
            verify(notificationHelper).buildLetterNotificationRequest(
                new HashMap<>(),
                TemplateName.DECISION_ISSUED_POST);
        }
    }

    @Nested
    class WhenCitizenDashboardEnabled {
        @BeforeEach
        void setUpFlags() {
            ReflectionTestUtils.setField(decisionIssuedNotification, "citizenDashboardEnabled", true);
            ReflectionTestUtils.setField(decisionIssuedNotification, "citizenDashboardUrl", "https://frontend.url/dashboard");
        }

        @Test
        void shouldNotifySubjectOfDecisionIssuedWithEmailWithUploadedDocument() {
            //Given
            final CaseData data = getMockCaseData();
            data.getCicCase().setContactPreferenceType(ContactPreferenceType.EMAIL);
            data.getCicCase().setEmail("testrepr@outlook.com");

            final UUID uuid = UUID.randomUUID();
            final OrderDecisionUploadCICDocument document = OrderDecisionUploadCICDocument.builder()
                .documentLink(Document.builder().binaryUrl("http://url/" + uuid).url("http://url/" + uuid).build())
                .documentEmailContent("content")
                .build();
            final CaseIssueDecision caseIssueDecision = CaseIssueDecision.builder()
                .decisionDocument(document)
                .decisionNotice(NoticeOption.UPLOAD_FROM_COMPUTER).build();
            data.setCaseIssueDecision(caseIssueDecision);

            //When
            when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
                .thenReturn(NotificationRequest.builder().build());
            when(notificationHelper.getSubjectCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());

            decisionIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

            //Then
            verify(notificationService).sendEmail(any(NotificationRequest.class),
                selectedDocumentsCaptor.capture(),
                eq(TEST_CASE_ID.toString()),
                eq(Party.SUBJECT));
            verify(notificationHelper).buildEmailNotificationRequest(
                eq(data.getCicCase().getEmail()),
                eq(true),
                anyMap(),
                templateVarsCaptor.capture(),
                eq(TemplateName.DECISION_ISSUED_EMAIL_NEW_CD));
            assertThat(selectedDocumentsCaptor.getValue()).hasSize(1);
            assertThat(selectedDocumentsCaptor.getValue().getFirst().getDocumentLink()).isEqualTo(document.getDocumentLink());

            assertThat(templateVarsCaptor.getValue()).containsKey(DASHBOARD_KEY);
        }

    }

    private CaseData getMockCaseData() {
        CicCase cicCase = CicCase.builder()
            .fullName("fullName").caseNumber(TEST_CASE_ID.toString())
            .build();

        return CaseData.builder().cicCase(cicCase).build();
    }

    @Test
    void shouldReturnCorrespondenceIdOfEmailSentToSubject() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setContactPreferenceType(ContactPreferenceType.EMAIL);
        data.getCicCase().setEmail("testSubject@outlook.com");

        when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        when(notificationHelper.getSubjectCommonVars(any(), any(CaseData.class))).thenReturn(new HashMap<>());
        when(notificationService.sendEmail(any(NotificationRequest.class), anyList(), eq(TEST_CASE_ID.toString()), eq(Party.SUBJECT)))
            .thenReturn(NotificationResponse.builder().id("correspondence-id").build());

        //When
        final String correspondenceId = decisionIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString(), Map.of());

        //Then
        assertThat(correspondenceId).isEqualTo("correspondence-id");
    }

    @Test
    void shouldExposeUploadedDecisionNoticeForLinkingToCorrespondence() {
        //Given
        final CaseData data = getMockCaseData();
        final UUID uuid = UUID.randomUUID();
        final OrderDecisionUploadCICDocument document = OrderDecisionUploadCICDocument.builder()
            .documentLink(Document.builder().binaryUrl("http://url/" + uuid).url("http://url/" + uuid).build())
            .documentEmailContent("content")
            .build();
        data.setCaseIssueDecision(CaseIssueDecision.builder()
            .decisionDocument(document)
            .decisionNotice(NoticeOption.UPLOAD_FROM_COMPUTER).build());

        //When
        final Map<String, String> documents = decisionIssuedNotification.getUploadedDocuments(data);

        //Then
        assertThat(documents).containsEntry(DECISION_NOTICE + 1, uuid.toString());
    }
}
