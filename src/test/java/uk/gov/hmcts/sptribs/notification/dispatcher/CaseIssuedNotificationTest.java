package uk.gov.hmcts.sptribs.notification.dispatcher;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.type.AddressGlobalUK;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.ccd.sdk.type.DynamicListElement;
import uk.gov.hmcts.ccd.sdk.type.DynamicMultiSelectList;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssue;
import uk.gov.hmcts.sptribs.caseworker.util.DocumentListUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType;
import uk.gov.hmcts.sptribs.ciccase.model.NotificationResponse;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.common.CommonConstants;
import uk.gov.hmcts.sptribs.document.model.CaseworkerCICDocument;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.notification.NotificationHelper;
import uk.gov.hmcts.sptribs.notification.NotificationServiceCIC;
import uk.gov.hmcts.sptribs.notification.TemplateName;
import uk.gov.hmcts.sptribs.notification.model.NotificationRequest;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;

@ExtendWith(MockitoExtension.class)
public class CaseIssuedNotificationTest {
    @Mock
    private NotificationServiceCIC notificationService;

    @Mock
    private NotificationHelper notificationHelper;

    @InjectMocks
    private CaseIssuedNotification caseIssuedNotification;

    public static final LocalDate TODAY = LocalDate.now();
    public static final String TODAY_FORMATTED = TODAY.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

    @Test
    void shouldNotifySubjectOfCaseIssuedCitizenWithEmail() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setContactPreferenceType(ContactPreferenceType.EMAIL);
        data.getCicCase().setEmail("TestSubject@outlook.com");

        //When
        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService).sendEmail(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()), eq(Party.SUBJECT));
        verify(notificationHelper).buildEmailNotificationRequest(
            data.getCicCase().getEmail(),
            Map.of(CommonConstants.CIC_CASE_SUBJECT_NAME,data.getCicCase().getFullName()),
            TemplateName.CASE_ISSUED_CITIZEN_EMAIL);
    }

    @Test
    void shouldNotifySubjectOfCaseIssuedCitizenWithPost() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setContactPreferenceType(ContactPreferenceType.POST);
        data.getCicCase().setAddress(new AddressGlobalUK("11", "JOHN", "STREET", "WINCHESTER", "COUNTY", "TW4 5BH", "UK"));

        //When
        when(notificationHelper.buildLetterNotificationRequest(anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService).sendLetter(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()));
        verify(notificationHelper).buildLetterNotificationRequest(
            Map.of(CommonConstants.CIC_CASE_SUBJECT_NAME, data.getCicCase().getFullName()),
            TemplateName.CASE_ISSUED_CITIZEN_POST);
    }

    @Test
    void shouldNotifyApplicantOfCaseIssuedCitizenWithEmail() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setApplicantFullName("appFullName");
        data.getCicCase().setApplicantContactDetailsPreference(ContactPreferenceType.EMAIL);
        data.getCicCase().setApplicantEmailAddress("TestApplicant@outlook.com");

        //When
        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToApplicant(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService).sendEmail(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()), eq(Party.APPLICANT));
        verify(notificationHelper).buildEmailNotificationRequest(
            data.getCicCase().getApplicantEmailAddress(),
            Map.of(CommonConstants.CIC_CASE_APPLICANT_NAME,data.getCicCase().getApplicantFullName()),
            TemplateName.CASE_ISSUED_CITIZEN_EMAIL);
    }

    @Test
    void shouldNotifyApplicantOfCaseIssuedCitizenWithPost() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setApplicantFullName("appFullName");
        data.getCicCase().setApplicantContactDetailsPreference(ContactPreferenceType.POST);
        data.getCicCase().setApplicantAddress(new AddressGlobalUK("11", "JOHN", "STREET", "WINCHESTER", "COUNTY", "TW4 5BH", "UK"));

        //When
        when(notificationHelper.buildLetterNotificationRequest(anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToApplicant(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService).sendLetter(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()));
        verify(notificationHelper).buildLetterNotificationRequest(
            Map.of(CommonConstants.CIC_CASE_APPLICANT_NAME,data.getCicCase().getApplicantFullName()),
            TemplateName.CASE_ISSUED_CITIZEN_POST);
    }

    @Test
    void shouldNotifyRepresentativeOfCaseIssuedCitizenWithEmail() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setRepresentativeFullName("repFullName");
        data.getCicCase().setRepresentativeEmailAddress("TestRepresentative@outlook.com");
        data.getCicCase().setRepresentativeContactDetailsPreference(ContactPreferenceType.EMAIL);

        //When
        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToRepresentative(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService).sendEmail(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()), eq(Party.REPRESENTATIVE));
        verify(notificationHelper).buildEmailNotificationRequest(
            data.getCicCase().getRepresentativeEmailAddress(),
            Map.of(CommonConstants.CIC_CASE_REPRESENTATIVE_NAME,data.getCicCase().getRepresentativeFullName()),
            TemplateName.CASE_ISSUED_CITIZEN_EMAIL);
    }

    @Test
    void shouldNotifyRepresentativeOfCaseIssuedCitizenWithPost() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setRepresentativeFullName("repFullName");
        data.getCicCase().setRepresentativeContactDetailsPreference(ContactPreferenceType.POST);
        data.getCicCase().setRepresentativeAddress(new AddressGlobalUK("11", "JOHN", "STREET", "WINCHESTER", "COUNTY", "TW4 5BH", "UK"));

        //When
        when(notificationHelper.buildLetterNotificationRequest(anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToRepresentative(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService).sendLetter(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()));
        verify(notificationHelper).buildLetterNotificationRequest(
            Map.of(CommonConstants.CIC_CASE_REPRESENTATIVE_NAME,data.getCicCase().getRepresentativeFullName()),
            TemplateName.CASE_ISSUED_CITIZEN_POST);
    }

    @Test
    void shouldNotifyRespondentOfCaseIssuedCitizenWithEmailWithoutAttachmentsDateInTime() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setRepresentativeFullName("respFullName");
        data.getCicCase().setRespondentEmail("testRespondentEmail@outlook.com");

        data.getCicCase().setRespondentBundleDueDate(TODAY);
        data.getCicCase().setIsCaseInTime(YesOrNo.YES);

        Map<String, Object> expectedMap = new HashMap<>();
        expectedMap.put(CommonConstants.CIC_CASE_RESPONDENT_NAME,data.getCicCase().getRespondentName());
        expectedMap.put(CommonConstants.CIC_BUNDLE_DUE_DATE_TEXT,
            "You should provide the tribunal and the Subject/Applicant/Representative with a case bundle by " + TODAY_FORMATTED);

        //When
        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService).sendEmail(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT));
        verify(notificationHelper).buildEmailNotificationRequest(
            data.getCicCase().getAlternativeRespondentEmail(),
            expectedMap,
            TemplateName.CASE_ISSUED_RESPONDENT_EMAIL);
    }

    @Test
    void shouldNotifyRespondentOfCaseIssuedCitizenWithEmailWithoutAttachmentsDateOutOfTime() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setRepresentativeFullName("respFullName");
        data.getCicCase().setRespondentEmail("testRespondentEmail@outlook.com");

        data.getCicCase().setRespondentBundleDueDate(TODAY);
        data.getCicCase().setIsCaseInTime(YesOrNo.NO);

        Map<String, Object> expectedMap = new HashMap<>();
        expectedMap.put(CommonConstants.CIC_CASE_RESPONDENT_NAME,data.getCicCase().getRespondentName());
        expectedMap.put(CommonConstants.CIC_BUNDLE_DUE_DATE_TEXT,
            "Out of time appeal - You should provide the tribunal with a case bundle by "
                + TODAY_FORMATTED
                + ". Do not issue to the Subject/Applicant/Representative until we notify you the appeal has been admitted.");

        //When
        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService).sendEmail(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT));
        verify(notificationHelper).buildEmailNotificationRequest(
            data.getCicCase().getAlternativeRespondentEmail(),
            expectedMap,
            TemplateName.CASE_ISSUED_RESPONDENT_EMAIL);
    }

    @Test
    void shouldCalculateMissingCaseTimingBeforeNotifyingRespondent() {
        CaseData data = getMockCaseData();
        data.getCicCase().setInitialCicaDecisionDate(LocalDate.of(2025, 1, 1));
        data.getCicCase().setCaseReceivedDate(LocalDate.of(2025, 3, 1));
        data.getCicCase().setRespondentBundleDueDate(TODAY);
        Map<String, Object> expectedVars = new HashMap<>();
        expectedVars.put(CommonConstants.CIC_CASE_RESPONDENT_NAME, data.getCicCase().getRespondentName());
        expectedVars.put(CommonConstants.CIC_BUNDLE_DUE_DATE_TEXT,
            "You should provide the tribunal and the Subject/Applicant/Representative with a case bundle by " + TODAY_FORMATTED);

        caseIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

        assertThat(data.getCicCase().getIsCaseInTime()).isEqualTo(YesOrNo.YES);
        verify(notificationHelper).buildEmailNotificationRequest(
            data.getCicCase().getAlternativeRespondentEmail(),
            expectedVars,
            TemplateName.CASE_ISSUED_RESPONDENT_EMAIL);
    }

    @Test
    void shouldSendWithoutAttachmentsWhenCaseIssueHasNoDocumentList() {
        CaseData data = getMockCaseData();
        data.getCicCase().setRespondentBundleDueDate(TODAY);
        data.getCicCase().setIsCaseInTime(YesOrNo.NO);
        data.setCaseIssue(new CaseIssue());

        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

        verify(notificationService).sendEmail(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT));
    }

    @Test
    void shouldSendWithoutAttachmentsWhenCaseIssueIsMissing() {
        CaseData data = getMockCaseData();
        data.setCaseIssue(null);
        data.getCicCase().setRespondentBundleDueDate(TODAY);
        data.getCicCase().setIsCaseInTime(YesOrNo.YES);
        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());

        caseIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

        verify(notificationService).sendEmail(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT));
    }


    @Test
    void shouldNotifyRespondentOfCaseIssuedCitizenWithEmailWithAttachmentsDateInTime() {
        final Document document = Document.builder()
            .filename("test file")
            .url("test.url/documentId")
            .binaryUrl("test.url/documentId/binary")
            .build();
        final CaseworkerCICDocument cicDocument = CaseworkerCICDocument.builder()
            .date(LocalDate.of(2025, 12, 11))
            .documentCategory(DocumentType.APPLICATION_FOR_AN_EXTENSION_OF_TIME)
            .documentEmailContent("description")
            .documentLink(document)
            .build();
        final List<ListValue<CaseworkerCICDocument>> applicantDocuments =
            List.of(ListValue.<CaseworkerCICDocument>builder().value(cicDocument).build());

        final CaseDetails<CaseData, State> caseDetails = CaseDetails.<CaseData, State>builder()
            .data(getMockCaseData())
            .build();
        final CaseData data = caseDetails.getData();
        final CicCase cicCase = data.getCicCase();
        cicCase.setApplicantDocumentsUploaded(applicantDocuments);


        cicCase.setRespondentBundleDueDate(TODAY);
        data.getCicCase().setIsCaseInTime(YesOrNo.YES);


        DynamicMultiSelectList dynamicMultiSelectList = DocumentListUtil.prepareDocumentList(data, "test.url");
        dynamicMultiSelectList.setValue(List.of(uk.gov.hmcts.ccd.sdk.type.DynamicListElement.builder()
            .code(dynamicMultiSelectList.getListItems().getFirst().getCode())
            .label("[another.pdf](test.url/documents/other-document-id/binary)")
            .build()));
        DocumentListUtil.getAllCaseDocuments(data);
        final CaseIssue caseIssue = CaseIssue.builder()
            .documentList(dynamicMultiSelectList)
            .build();

        data.setCaseIssue(caseIssue);
        data.getCicCase().setRepresentativeFullName("respFullName");

        Map<String, Object> expectedMap = new HashMap<>();
        expectedMap.put(CommonConstants.CIC_CASE_RESPONDENT_NAME,data.getCicCase().getRespondentName());
        expectedMap.put(CommonConstants.CIC_BUNDLE_DUE_DATE_TEXT,
            "You should provide the tribunal and the Subject/Applicant/Representative with a case bundle by "
                + TODAY_FORMATTED);

        //When
        when(notificationHelper.buildDocumentListFromDocuments(List.of(cicDocument), 5))
            .thenReturn(getDocumentUploadMap());
        when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService)
            .sendEmail(any(NotificationRequest.class), eq(List.of(cicDocument)), eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT));
        verify(notificationHelper).buildEmailNotificationRequest(
            data.getCicCase().getAlternativeRespondentEmail(),
            true,
            getDocumentUploadMap(),
            expectedMap,
            TemplateName.CASE_ISSUED_RESPONDENT_EMAIL);

    }

    @Test
    void shouldNotifyRespondentOfCaseIssuedCitizenWithEmailWithAttachmentsDateOutOfTime() {
        final Document document = Document.builder()
            .filename("test file")
            .url("test.url/documentId")
            .binaryUrl("test.url/documentId/binary")
            .build();
        final CaseworkerCICDocument cicDocument = CaseworkerCICDocument.builder()
            .date(LocalDate.of(2025, 12, 11))
            .documentCategory(DocumentType.APPLICATION_FOR_AN_EXTENSION_OF_TIME)
            .documentEmailContent("description")
            .documentLink(document)
            .build();
        final List<ListValue<CaseworkerCICDocument>> applicantDocuments =
            List.of(ListValue.<CaseworkerCICDocument>builder().value(cicDocument).build());

        final CaseDetails<CaseData, State> caseDetails = CaseDetails.<CaseData, State>builder()
                .data(getMockCaseData())
                .build();
        final CaseData data = caseDetails.getData();
        final CicCase cicCase = data.getCicCase();
        cicCase.setApplicantDocumentsUploaded(applicantDocuments);

        data.getCicCase().setRespondentBundleDueDate(TODAY);
        data.getCicCase().setIsCaseInTime(YesOrNo.NO);

        DynamicMultiSelectList dynamicMultiSelectList = DocumentListUtil.prepareDocumentList(data, "test.url");
        dynamicMultiSelectList.setValue(dynamicMultiSelectList.getListItems());
        DocumentListUtil.getAllCaseDocuments(data);
        final CaseIssue caseIssue = CaseIssue.builder()
                .documentList(dynamicMultiSelectList)
                .build();

        data.setCaseIssue(caseIssue);
        data.getCicCase().setRepresentativeFullName("respFullName");

        Map<String, Object> expectedMap = new HashMap<>();
        expectedMap.put(CommonConstants.CIC_CASE_RESPONDENT_NAME,data.getCicCase().getRespondentName());
        expectedMap.put(CommonConstants.CIC_BUNDLE_DUE_DATE_TEXT,
            "Out of time appeal - You should provide the tribunal with a case bundle by " + TODAY_FORMATTED
                + ". Do not issue to the Subject/Applicant/Representative until we notify you the appeal has been admitted.");

        //When
        when(notificationHelper.buildDocumentListFromDocuments(List.of(cicDocument), 5))
            .thenReturn(getDocumentUploadMap());
        when(notificationHelper.buildEmailNotificationRequest(any(), anyBoolean(), anyMap(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        caseIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

        //Then
        verify(notificationService)
            .sendEmail(any(NotificationRequest.class), eq(List.of(cicDocument)), eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT));
        verify(notificationHelper).buildEmailNotificationRequest(
            data.getCicCase().getAlternativeRespondentEmail(),
            true,
            getDocumentUploadMap(),
            expectedMap,
            TemplateName.CASE_ISSUED_RESPONDENT_EMAIL);

    }

    private CaseData getMockCaseData() {
        final CicCase cicCase = CicCase.builder()
            .fullName("fullName")
            .caseNumber(TEST_CASE_ID.toString())
            .build();

        return CaseData.builder()
            .cicCase(cicCase)
            .build();
    }

    private Map<String, String> getDocumentUploadMap() {
        return Map.of(
            "CaseDocument1", "documentId",
            "CaseDocument2", "",
            "CaseDocument3", "",
            "CaseDocument4", "",
            "CaseDocument5", "",
            "DocumentAvailable1", "yes",
            "DocumentAvailable2", "no",
            "DocumentAvailable3", "no",
            "DocumentAvailable4", "no",
            "DocumentAvailable5", "no");
    }

    @Test
    void shouldReturnCorrespondenceIdOfEmailSentToRespondent() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setRespondentEmail("testRespondentEmail@outlook.com");
        data.getCicCase().setRespondentBundleDueDate(TODAY);
        data.getCicCase().setIsCaseInTime(YesOrNo.YES);

        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());
        when(notificationService.sendEmail(any(NotificationRequest.class), eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT)))
            .thenReturn(NotificationResponse.builder().id("correspondence-id").build());

        //When
        final String correspondenceId = caseIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString(), Map.of());

        //Then
        assertThat(correspondenceId).isEqualTo("correspondence-id");
    }

    @Test
    void shouldNotReturnCorrespondenceIdForPartiesWhoReceiveNoDocuments() {
        //Given
        final CaseData data = getMockCaseData();
        data.getCicCase().setContactPreferenceType(ContactPreferenceType.EMAIL);
        data.getCicCase().setEmail("TestSubject@outlook.com");

        when(notificationHelper.buildEmailNotificationRequest(any(), anyMap(), any(TemplateName.class)))
            .thenReturn(NotificationRequest.builder().build());

        //When
        final String correspondenceId = caseIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString(), Map.of());

        //Then
        assertThat(correspondenceId).isNull();
    }

    @Test
    void shouldHaveNoDocumentsToLinkWhenNoCaseIssueDocumentsSelected() {
        //Given
        final CaseData data = getMockCaseData();
        data.setCaseIssue(CaseIssue.builder()
            .documentList(DynamicMultiSelectList.builder().value(List.of()).listItems(List.of()).build())
            .build());

        //Then
        assertThat(caseIssuedNotification.getUploadedDocuments(data)).isNull();
    }

    @Test
    void shouldExposeSelectedCaseIssueDocumentsForLinkingToCorrespondence() {
        //Given
        final Document document = Document.builder()
            .filename("test file")
            .url("test.url/documentId")
            .binaryUrl("test.url/documentId/binary")
            .build();
        final CaseworkerCICDocument cicDocument = CaseworkerCICDocument.builder()
            .date(LocalDate.of(2025, 12, 11))
            .documentCategory(DocumentType.APPLICATION_FOR_AN_EXTENSION_OF_TIME)
            .documentEmailContent("description")
            .documentLink(document)
            .build();
        final CaseData data = getMockCaseData();
        data.getCicCase().setApplicantDocumentsUploaded(
            List.of(ListValue.<CaseworkerCICDocument>builder().value(cicDocument).build()));

        final DynamicMultiSelectList documentList = DocumentListUtil.prepareDocumentList(data, "test.url");
        documentList.setValue(List.of(DynamicListElement.builder()
            .code(documentList.getListItems().getFirst().getCode())
            .label("[another.pdf](test.url/documents/other-document-id/binary)")
            .build()));
        DocumentListUtil.getAllCaseDocuments(data);
        data.setCaseIssue(CaseIssue.builder().documentList(documentList).build());

        when(notificationHelper.buildDocumentListFromDocuments(List.of(cicDocument), 5)).thenReturn(getDocumentUploadMap());

        //Then
        assertThat(caseIssuedNotification.getUploadedDocuments(data)).isEqualTo(getDocumentUploadMap());
    }
}
