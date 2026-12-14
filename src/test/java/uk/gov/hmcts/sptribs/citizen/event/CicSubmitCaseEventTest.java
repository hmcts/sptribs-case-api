package uk.gov.hmcts.sptribs.citizen.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.ccd.sdk.type.FlagDetail;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType;
import uk.gov.hmcts.sptribs.ciccase.model.DssCaseData;
import uk.gov.hmcts.sptribs.ciccase.model.LanguagePreference;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.ciccase.model.access.Permissions;
import uk.gov.hmcts.sptribs.common.config.AppsConfig;
import uk.gov.hmcts.sptribs.constants.CommonConstants;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.model.CitizenCICDocument;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.notification.exception.NotificationException;
import uk.gov.hmcts.sptribs.testutil.TestDataHelper;
import uk.gov.hmcts.sptribs.util.AppsUtil;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static uk.gov.hmcts.sptribs.caseworker.util.CaseFlagsUtil.WELSH_FLAG_CODE;
import static uk.gov.hmcts.sptribs.ciccase.model.LanguagePreference.WELSH;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_WA_CONFIG_USER;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.createCaseDataConfigBuilder;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.getEventsFrom;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.CASE_DATA_CIC_ID;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.CASE_DATA_FILE_CIC;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_AUTHORIZATION_TOKEN;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID_HYPHENATED;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_FIRST_NAME;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_SOLICITOR_EMAIL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_SOLICITOR_NAME;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_UPDATE_CASE_EMAIL_ADDRESS;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.LOCAL_DATE_TIME;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;
import static uk.gov.hmcts.sptribs.testutil.TestEventConstants.CITIZEN_CIC_SUBMIT_CASE;
import static uk.gov.hmcts.sptribs.testutil.TestFileUtil.loadJson;

@ExtendWith({MockitoExtension.class})
class CicSubmitCaseEventTest {
    final ConfigBuilderImpl<CaseData, State, UserRole> configBuilder = createCaseDataConfigBuilder();

    @InjectMocks
    private CicSubmitCaseEvent cicSubmitCaseEvent;

    @Mock
    private DssApplicationReceivedNotification dssApplicationReceivedNotification;

    @Mock
    private AppsConfig appsConfig;

    @Mock
    private AppsConfig.AppsDetails cicAppDetail;

    @Mock
    private HttpServletRequest request;

    @Mock
    private IdamService idamService;

    @Mock
    private DocumentsService documentsService;

    @BeforeEach
    public void setUp() {
        cicAppDetail = new AppsConfig.AppsDetails();
        cicAppDetail.setCaseType(CommonConstants.ST_CIC_CASE_TYPE);
        cicAppDetail.setJurisdiction(CommonConstants.ST_CIC_JURISDICTION);
        cicAppDetail.setCaseTypeOfApplication(List.of(CASE_DATA_CIC_ID));
        final AppsConfig.EventsConfig eventsConfig = new AppsConfig.EventsConfig();
        eventsConfig.setSubmitEvent(CITIZEN_CIC_SUBMIT_CASE);

        cicAppDetail.setEventIds(eventsConfig);
    }

    @Test
    void shouldAddPublishToCamundaWhenWAIsEnabled() {
        when(appsConfig.getApps()).thenReturn(List.of(cicAppDetail));

        cicSubmitCaseEvent.configure(configBuilder);

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::getId)
            .contains(AppsUtil.getExactAppsDetailsByCaseType(appsConfig, CommonConstants.ST_CIC_CASE_TYPE).getEventIds()
                .getSubmitEvent());

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::isPublishToCamunda)
            .contains(true);

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::getGrants)
            .extracting(map -> map.containsKey(ST_CIC_WA_CONFIG_USER))
            .contains(true);

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::getGrants)
            .extracting(map -> map.get(ST_CIC_WA_CONFIG_USER))
            .contains(Permissions.CREATE_READ_UPDATE);
    }


    @Test
    void shouldGetDocumentRelevanceAndAdditionalInformationFromCaseData() {
        final Document genericTestDocument = Document.builder().build();
        final String genericAdditionalInformation = "this is some additional information about the case";
        final String genericTestDocumentRelevance1 = "this document is relevant because it is important to the case";
        final String genericTestDocumentRelevance2 = "this document is also relevant because it is also important to the case";

        final CitizenCICDocument dssTribunalForm = new CitizenCICDocument();
        dssTribunalForm.setDocumentLink(genericTestDocument);
        final ListValue<CitizenCICDocument> tribunalFormDocListValue = new ListValue<>();
        tribunalFormDocListValue.setValue(dssTribunalForm);

        final CitizenCICDocument dssSupportingDoc = new CitizenCICDocument();
        dssSupportingDoc.setDocumentLink(genericTestDocument);
        final ListValue<CitizenCICDocument> supportingDocListValue = new ListValue<>();
        supportingDocListValue.setValue(dssSupportingDoc);

        final CitizenCICDocument dssOtherInfoDoc1 = new CitizenCICDocument();
        dssOtherInfoDoc1.setDocumentLink(genericTestDocument);
        dssOtherInfoDoc1.setComment(genericTestDocumentRelevance1);
        final ListValue<CitizenCICDocument> otherInfoDocListValue1 = new ListValue<>();
        otherInfoDocListValue1.setValue(dssOtherInfoDoc1);

        final CitizenCICDocument dssOtherInfoDoc2 = new CitizenCICDocument();
        dssOtherInfoDoc2.setDocumentLink(genericTestDocument);
        dssOtherInfoDoc2.setComment(genericTestDocumentRelevance2);
        final ListValue<CitizenCICDocument> otherInfoDocListValue2 = new ListValue<>();
        otherInfoDocListValue2.setValue(dssOtherInfoDoc2);

        final DssCaseData dssCaseData = DssCaseData.builder()
            .caseTypeOfApplication(CASE_DATA_CIC_ID)
            .otherInfoDocuments(List.of(otherInfoDocListValue1, otherInfoDocListValue2))
            .supportingDocuments(List.of(supportingDocListValue))
            .tribunalFormDocuments(List.of(tribunalFormDocListValue))
            .subjectFullName(TEST_FIRST_NAME)
            .representation(YesOrNo.YES)
            .representationQualified(YesOrNo.YES)
            .representativeEmailAddress(TEST_SOLICITOR_EMAIL)
            .representativeFullName(TEST_SOLICITOR_NAME)
            .additionalInformation(genericAdditionalInformation)
            .build();

        final CicCase cicCase = CicCase.builder().build();
        final CaseData caseData = caseData();
        caseData.setCicCase(cicCase);
        caseData.setDssCaseData(dssCaseData);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setId(TEST_CASE_ID);
        updatedCaseDetails.setCreatedDate(LOCAL_DATE_TIME);
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        updatedCaseDetails.setData(caseData);

        when(request.getHeader(AUTHORIZATION)).thenReturn(TEST_AUTHORIZATION_TOKEN);
        when(idamService.retrieveUser(TEST_AUTHORIZATION_TOKEN)).thenReturn(TestDataHelper.getUser());

        final CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();

        final AboutToStartOrSubmitResponse<CaseData, State> response =
            cicSubmitCaseEvent.aboutToSubmit(updatedCaseDetails, beforeDetails);

        verify(documentsService, times(1)).buildAndSaveNewDocumentEntity(
            eq(genericTestDocument), eq(TEST_CASE_ID), eq(DocumentType.DSS_TRIBUNAL_FORM), eq(CaseDocumentType.APPLICATION)
        );

        verify(documentsService, times(1)).buildAndSaveNewDocumentEntity(
            eq(genericTestDocument), eq(TEST_CASE_ID), eq(DocumentType.DSS_SUPPORTING), eq(CaseDocumentType.APPLICATION)
        );

        verify(documentsService, times(2)).buildAndSaveNewDocumentEntity(
            eq(genericTestDocument), eq(TEST_CASE_ID), eq(DocumentType.DSS_OTHER), eq(CaseDocumentType.APPLICATION)
        );

        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded().getFirst().getValue().getDocumentEmailContent())
            .isEqualTo(genericTestDocumentRelevance1);
        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded().get(1).getValue().getDocumentEmailContent())
            .isEqualTo(genericTestDocumentRelevance2);
        assertThat(response.getData().getMessages().getFirst().getValue().getMessage()).isEqualTo(genericAdditionalInformation);
        assertThat(response.getData().getMessages().getFirst().getValue().getDateReceived())
            .isEqualTo(LocalDate.now());
        assertThat(response.getData().getMessages().getFirst().getValue().getReceivedFrom())
            .isEqualTo(TestDataHelper.getUser().getUserInfo().getName());
    }

    @Test
    void shouldUpdateCaseDetails() {
        final CitizenCICDocument dssDoc = new CitizenCICDocument();
        dssDoc.setDocumentLink(Document.builder().build());
        final ListValue<CitizenCICDocument> listValue = new ListValue<>();
        listValue.setValue(dssDoc);
        final DssCaseData dssCaseData = DssCaseData.builder()
            .caseTypeOfApplication(CASE_DATA_CIC_ID)
            .otherInfoDocuments(List.of(listValue))
            .supportingDocuments(List.of(listValue))
            .tribunalFormDocuments(List.of(listValue))
            .subjectFullName(TEST_FIRST_NAME)
            .representation(YesOrNo.YES)
            .representationQualified(YesOrNo.YES)
            .representativeEmailAddress(TEST_SOLICITOR_EMAIL)
            .representativeFullName(TEST_SOLICITOR_NAME)
            .build();

        final CicCase cicCase = CicCase.builder().build();
        final CaseData caseData = caseData();
        caseData.setCicCase(cicCase);
        caseData.setDssCaseData(dssCaseData);
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        final CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();
        updatedCaseDetails.setId(TEST_CASE_ID);
        updatedCaseDetails.setCreatedDate(LOCAL_DATE_TIME);
        updatedCaseDetails.setData(caseData);

        final AboutToStartOrSubmitResponse<CaseData, State> response =
            cicSubmitCaseEvent.aboutToSubmit(updatedCaseDetails, beforeDetails);

        verify(documentsService, times(1)).buildAndSaveNewDocumentEntity(
            eq(dssDoc.getDocumentLink()), eq(TEST_CASE_ID), eq(DocumentType.DSS_OTHER), eq(CaseDocumentType.APPLICATION)
        );

        verify(documentsService, times(1)).buildAndSaveNewDocumentEntity(
            eq(dssDoc.getDocumentLink()), eq(TEST_CASE_ID), eq(DocumentType.DSS_SUPPORTING), eq(CaseDocumentType.APPLICATION)
        );

        verify(documentsService, times(1)).buildAndSaveNewDocumentEntity(
            eq(dssDoc.getDocumentLink()), eq(TEST_CASE_ID), eq(DocumentType.DSS_TRIBUNAL_FORM), eq(CaseDocumentType.APPLICATION)
        );

        assertThat(response).isNotNull();
        assertThat(response.getData().getDssCaseData().getOtherInfoDocuments()).isEmpty();
        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded()).hasSize(3);
        assertThat(response.getData().getCicCase().getRepresentativeContactDetailsPreference()).isEqualTo(ContactPreferenceType.EMAIL);
        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded().getFirst().getValue().getDocumentCategory())
            .isEqualTo(DocumentType.DSS_OTHER);
        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded().getFirst().getValue().getDate())
            .isEqualTo(LocalDate.now());
        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded().get(1).getValue().getDocumentCategory())
            .isEqualTo(DocumentType.DSS_SUPPORTING);
        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded().get(1).getValue().getDate()).isEqualTo(LocalDate.now());
        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded().get(2).getValue().getDocumentCategory())
            .isEqualTo(DocumentType.DSS_TRIBUNAL_FORM);
        assertThat(response.getData().getCicCase().getApplicantDocumentsUploaded().get(2).getValue().getDate()).isEqualTo(LocalDate.now());
        assertThat(response.getData().getCaseFlags()).isNotNull();
        assertThat(response.getData().getSubjectFlags()).isNotNull();
        assertThat(response.getData().getSubjectFlags().getPartyName()).isEqualTo(TEST_FIRST_NAME);
        assertThat(response.getData().getSubjectFlags().getRoleOnCase()).isEqualTo("subject");
        assertThat(response.getData().getRepresentativeFlags()).isNotNull();
        assertThat(response.getData().getRepresentativeFlags().getPartyName()).isEqualTo(TEST_SOLICITOR_NAME);
        assertThat(response.getData().getRepresentativeFlags().getRoleOnCase()).isEqualTo("Representative");
        assertThat(response.getData().getCaseNameHmctsInternal()).isEqualTo(TEST_FIRST_NAME);
    }

    @Test
    void shouldMapWelshLanguagePreferenceAndApplyWelshFlagOnAboutToSubmit() {
        final DssCaseData dssCaseData = DssCaseData.builder()
            .caseTypeOfApplication(CASE_DATA_CIC_ID)
            .subjectFullName(TEST_FIRST_NAME)
            .languagePreference(WELSH)
            .build();

        final CaseData caseData = caseData();
        caseData.setCicCase(CicCase.builder().build());
        caseData.setDssCaseData(dssCaseData);
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setId(TEST_CASE_ID);
        updatedCaseDetails.setCreatedDate(LOCAL_DATE_TIME);
        updatedCaseDetails.setData(caseData);

        final CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();

        final AboutToStartOrSubmitResponse<CaseData, State> response =
            cicSubmitCaseEvent.aboutToSubmit(updatedCaseDetails, beforeDetails);

        assertThat(response.getData().getCyLanguagePreference()).isEqualTo(YesOrNo.YES);

        List<ListValue<FlagDetail>> welshFlags = response.getData().getCaseFlags().getDetails().stream()
            .filter(flag -> flag != null && flag.getValue() != null)
            .filter(flag -> WELSH_FLAG_CODE.equals(flag.getValue().getFlagCode()))
            .toList();

        assertThat(welshFlags).hasSize(1);
        assertThat(welshFlags.getFirst().getValue().getStatus()).isEqualTo("Active");
    }

    @Test
    void shouldMapNonWelshLanguagePreferenceToNoWithoutWelshFlagOnAboutToSubmit() {
        final DssCaseData dssCaseData = DssCaseData.builder()
            .caseTypeOfApplication(CASE_DATA_CIC_ID)
            .subjectFullName(TEST_FIRST_NAME)
            .languagePreference(LanguagePreference.ENGLISH)
            .build();

        final CaseData caseData = caseData();
        caseData.setCicCase(CicCase.builder().build());
        caseData.setDssCaseData(dssCaseData);
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setId(TEST_CASE_ID);
        updatedCaseDetails.setCreatedDate(LOCAL_DATE_TIME);
        updatedCaseDetails.setData(caseData);

        final CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();

        final AboutToStartOrSubmitResponse<CaseData, State> response =
            cicSubmitCaseEvent.aboutToSubmit(updatedCaseDetails, beforeDetails);

        assertThat(response.getData().getCyLanguagePreference()).isEqualTo(YesOrNo.NO);
        assertThat(response.getData().getCaseFlags().getDetails().stream()
            .filter(flag -> flag != null && flag.getValue() != null)
            .noneMatch(flag -> WELSH_FLAG_CODE.equals(flag.getValue().getFlagCode())))
            .isTrue();
    }

    @Test
    void shouldSubmitEventThroughSubmittedCallbackWithNotification() throws IOException {
        final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String caseDataJson = loadJson(CASE_DATA_FILE_CIC);
        final CaseData caseBeforeData = mapper.readValue(caseDataJson, CaseData.class);

        final CaseDetails<CaseData, State> beforeCaseDetails = new CaseDetails<>();
        beforeCaseDetails.setData(caseBeforeData);
        beforeCaseDetails.setState(State.Submitted);
        beforeCaseDetails.setId(TEST_CASE_ID);
        beforeCaseDetails.setCreatedDate(LOCAL_DATE_TIME);

        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        CaseData caseData = mapper.readValue(caseDataJson, CaseData.class);
        caseDetails.setData(caseData);
        caseDetails.setState(State.Submitted);
        caseDetails.setId(TEST_CASE_ID);
        caseDetails.setCreatedDate(LOCAL_DATE_TIME);

        caseDetails.getData().getDssCaseData().setSubjectFullName(TEST_FIRST_NAME);
        caseDetails.getData().getDssCaseData().setSubjectEmailAddress(TEST_UPDATE_CASE_EMAIL_ADDRESS);
        caseDetails.getData().getDssCaseData().setRepresentativeFullName(TEST_FIRST_NAME);
        caseDetails.getData().getDssCaseData().setRepresentativeEmailAddress(TEST_UPDATE_CASE_EMAIL_ADDRESS);

        when(appsConfig.getApps()).thenReturn(List.of(cicAppDetail));
        cicSubmitCaseEvent.configure(configBuilder);

        AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmitResponse = cicSubmitCaseEvent.aboutToSubmit(
            caseDetails,
            beforeCaseDetails
        );

        assertThat(aboutToSubmitResponse.getState()).isEqualTo(State.DSS_Submitted);
        assertThat(aboutToSubmitResponse.getData().getDssQuestion1()).isEqualTo("Full Name");
        assertThat(aboutToSubmitResponse.getData().getDssQuestion2()).isEqualTo("Date of Birth");
        assertThat(aboutToSubmitResponse.getData().getDssAnswer1()).isEqualTo("case_data.dssCaseDataSubjectFullName");
        assertThat(aboutToSubmitResponse.getData().getDssAnswer2()).isEqualTo("case_data.dssCaseDataSubjectDateOfBirth");
        assertThat(aboutToSubmitResponse.getData().getDssHeaderDetails()).isEqualTo("Subject of this case");

        SubmittedCallbackResponse submittedResponse = cicSubmitCaseEvent.submitted(caseDetails, beforeCaseDetails);

        assertThat(submittedResponse.getConfirmationHeader())
            .isEqualTo("# Application Received \n## A notification has been sent to: Subject, Representative");
        verify(dssApplicationReceivedNotification).sendToSubject(any(CaseData.class), any());
        verify(dssApplicationReceivedNotification).sendToRepresentative(any(CaseData.class), any());
    }

    @Test
    void shouldSubmitEventThroughSubmittedCallbackWithoutNotificationParties() throws IOException {
        final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        String caseDataJson = loadJson(CASE_DATA_FILE_CIC);
        final CaseData caseBeforeData = mapper.readValue(caseDataJson, CaseData.class);

        final CaseDetails<CaseData, State> beforeCaseDetails = new CaseDetails<>();
        beforeCaseDetails.setData(caseBeforeData);
        beforeCaseDetails.setState(State.Submitted);
        beforeCaseDetails.setId(TEST_CASE_ID);
        beforeCaseDetails.setCreatedDate(LOCAL_DATE_TIME);

        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        CaseData caseData = mapper.readValue(caseDataJson, CaseData.class);
        caseDetails.setData(caseData);
        caseDetails.setState(State.Submitted);
        caseDetails.setId(TEST_CASE_ID);
        caseDetails.setCreatedDate(LOCAL_DATE_TIME);

        caseDetails.getData().getDssCaseData().setSubjectFullName(TEST_FIRST_NAME);
        caseDetails.getData().getDssCaseData().setRepresentativeFullName(TEST_FIRST_NAME);

        when(appsConfig.getApps()).thenReturn(List.of(cicAppDetail));
        cicSubmitCaseEvent.configure(configBuilder);

        AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmitResponse = cicSubmitCaseEvent.aboutToSubmit(
            caseDetails,
            beforeCaseDetails
        );

        assertThat(aboutToSubmitResponse.getState()).isEqualTo(State.DSS_Submitted);
        assertThat(aboutToSubmitResponse.getData().getDssQuestion1()).isEqualTo("Full Name");
        assertThat(aboutToSubmitResponse.getData().getDssQuestion2()).isEqualTo("Date of Birth");
        assertThat(aboutToSubmitResponse.getData().getDssAnswer1()).isEqualTo("case_data.dssCaseDataSubjectFullName");
        assertThat(aboutToSubmitResponse.getData().getDssAnswer2()).isEqualTo("case_data.dssCaseDataSubjectDateOfBirth");
        assertThat(aboutToSubmitResponse.getData().getDssHeaderDetails()).isEqualTo("Subject of this case");

        SubmittedCallbackResponse submittedResponse = cicSubmitCaseEvent.submitted(caseDetails, beforeCaseDetails);

        assertThat(submittedResponse.getConfirmationHeader())
            .isEqualTo("# Application Received %n##");
    }

    @Test
    void shouldCatchErrorIfSendEmailNotificationFails() {
        CaseData caseData = CaseData.builder().build();
        DssCaseData dssCaseData = DssCaseData.builder().build();
        dssCaseData.setSubjectEmailAddress(TEST_UPDATE_CASE_EMAIL_ADDRESS);
        dssCaseData.setRepresentativeEmailAddress(TEST_UPDATE_CASE_EMAIL_ADDRESS);
        caseData.setDssCaseData(dssCaseData);

        final CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setId(TEST_CASE_ID);
        details.setData(caseData);

        doThrow(NotificationException.class)
            .when(dssApplicationReceivedNotification)
            .sendToSubject(any(CaseData.class), anyString());
        doThrow(NotificationException.class)
            .when(dssApplicationReceivedNotification)
            .sendToRepresentative(any(DssCaseData.class), anyString());

        SubmittedCallbackResponse response = cicSubmitCaseEvent.submitted(details, details);

        assertThat(response.getConfirmationHeader())
            .contains("# Application Received notification failed %n## Please resend the notification");
    }

    @Test
    void shouldStoreErrorsWhenBuildAndSaveNewDocumentEntityThrowsRuntimeException() {
        final Document genericTestDocument = Document.builder().filename("test.pdf").build();

        final CitizenCICDocument dssTribunalForm = new CitizenCICDocument();
        dssTribunalForm.setDocumentLink(genericTestDocument);
        final ListValue<CitizenCICDocument> tribunalFormDocListValue = new ListValue<>();
        tribunalFormDocListValue.setValue(dssTribunalForm);

        final DssCaseData dssCaseData = DssCaseData.builder()
            .caseTypeOfApplication(CASE_DATA_CIC_ID)
            .tribunalFormDocuments(List.of(tribunalFormDocListValue))
            .subjectFullName(TEST_FIRST_NAME)
            .representation(YesOrNo.YES)
            .representationQualified(YesOrNo.YES)
            .representativeEmailAddress(TEST_SOLICITOR_EMAIL)
            .representativeFullName(TEST_SOLICITOR_NAME)
            .build();

        final CicCase cicCase = CicCase.builder().build();
        final CaseData caseData = caseData();
        caseData.setCicCase(cicCase);
        caseData.setDssCaseData(dssCaseData);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setId(TEST_CASE_ID);
        updatedCaseDetails.setCreatedDate(LOCAL_DATE_TIME);
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        updatedCaseDetails.setData(caseData);

        final CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();

        doThrow(new RuntimeException("Error saving document entity to database"))
            .when(documentsService).buildAndSaveNewDocumentEntity(any(), eq(TEST_CASE_ID),
                eq(DocumentType.DSS_TRIBUNAL_FORM), eq(CaseDocumentType.APPLICATION));

        final AboutToStartOrSubmitResponse<CaseData, State> response =
            cicSubmitCaseEvent.aboutToSubmit(updatedCaseDetails, beforeDetails);

        assertThat(response.getErrors()).hasSize(1);
        assertThat(response.getErrors()).contains("Error saving document with filename: " + genericTestDocument.getFilename());

        verify(documentsService, times(1)).buildAndSaveNewDocumentEntity(
            any(), eq(TEST_CASE_ID), eq(DocumentType.DSS_TRIBUNAL_FORM), eq(CaseDocumentType.APPLICATION)
        );

        genericTestDocument.setFilename(null);
        dssTribunalForm.setDocumentLink(genericTestDocument);
        tribunalFormDocListValue.setValue(dssTribunalForm);
        dssCaseData.setTribunalFormDocuments(List.of(tribunalFormDocListValue));
        updatedCaseDetails.setData(caseData);

        final AboutToStartOrSubmitResponse<CaseData, State> nullFilenameResponse =
            cicSubmitCaseEvent.aboutToSubmit(updatedCaseDetails, beforeDetails);

        assertThat(nullFilenameResponse.getErrors()).hasSize(1);
        assertThat(nullFilenameResponse.getErrors()).contains("Error saving document with no filename");

        genericTestDocument.setFilename("");
        dssTribunalForm.setDocumentLink(genericTestDocument);
        tribunalFormDocListValue.setValue(dssTribunalForm);
        dssCaseData.setTribunalFormDocuments(List.of(tribunalFormDocListValue));
        updatedCaseDetails.setData(caseData);

        final AboutToStartOrSubmitResponse<CaseData, State> emptyFilenameResponse =
            cicSubmitCaseEvent.aboutToSubmit(updatedCaseDetails, beforeDetails);

        assertThat(emptyFilenameResponse.getErrors()).hasSize(1);
        assertThat(emptyFilenameResponse.getErrors()).contains("Error saving document with no filename");
    }

    @Test
    void shouldStoreErrorsWhenBuildAndSaveNewDocumentEntityThrowsRuntimeExceptionForMultipleDocuments() {
        final Document testHappyDocument = Document.builder().filename("happy_file.pdf").build();
        final Document testUnhappyDocument = Document.builder().filename("unhappy_file.pdf").build();

        final CitizenCICDocument dssTribunalForm = new CitizenCICDocument();
        dssTribunalForm.setDocumentLink(testUnhappyDocument);
        final ListValue<CitizenCICDocument> tribunalFormDocListValue = new ListValue<>();
        tribunalFormDocListValue.setValue(dssTribunalForm);

        final CitizenCICDocument dssSupportingDoc = new CitizenCICDocument();
        dssSupportingDoc.setDocumentLink(testHappyDocument);
        final ListValue<CitizenCICDocument> supportingDocListValue = new ListValue<>();
        supportingDocListValue.setValue(dssSupportingDoc);

        final CitizenCICDocument dssOtherInfoDoc = new CitizenCICDocument();
        dssOtherInfoDoc.setDocumentLink(Document.builder().filename("").build());
        final ListValue<CitizenCICDocument> otherInfoDocListValue = new ListValue<>();
        otherInfoDocListValue.setValue(dssOtherInfoDoc);

        final DssCaseData dssCaseData = DssCaseData.builder()
            .caseTypeOfApplication(CASE_DATA_CIC_ID)
            .tribunalFormDocuments(List.of(tribunalFormDocListValue))
            .supportingDocuments(List.of(supportingDocListValue))
            .otherInfoDocuments(List.of(otherInfoDocListValue))
            .subjectFullName(TEST_FIRST_NAME)
            .representation(YesOrNo.YES)
            .representationQualified(YesOrNo.YES)
            .representativeEmailAddress(TEST_SOLICITOR_EMAIL)
            .representativeFullName(TEST_SOLICITOR_NAME)
            .build();

        final CicCase cicCase = CicCase.builder().build();
        final CaseData caseData = caseData();
        caseData.setCicCase(cicCase);
        caseData.setDssCaseData(dssCaseData);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setId(TEST_CASE_ID);
        updatedCaseDetails.setCreatedDate(LOCAL_DATE_TIME);
        caseData.setHyphenatedCaseRef(TEST_CASE_ID_HYPHENATED);
        updatedCaseDetails.setData(caseData);

        final CaseDetails<CaseData, State> beforeDetails = new CaseDetails<>();

        doThrow(new RuntimeException("Error saving document entity to database"))
            .when(documentsService).buildAndSaveNewDocumentEntity(
                argThat(doc -> "unhappy_file.pdf".equals(doc.getFilename())
                    || "".equals(doc.getFilename())),
                eq(TEST_CASE_ID), eq(DocumentType.DSS_TRIBUNAL_FORM), eq(CaseDocumentType.APPLICATION));

        doNothing().when(documentsService).buildAndSaveNewDocumentEntity(
            argThat(doc -> "happy_file.pdf".equals(doc.getFilename())),
            eq(TEST_CASE_ID), eq(DocumentType.DSS_SUPPORTING), eq(CaseDocumentType.APPLICATION));

        final AboutToStartOrSubmitResponse<CaseData, State> response =
            cicSubmitCaseEvent.aboutToSubmit(updatedCaseDetails, beforeDetails);

        assertThat(response.getErrors()).hasSize(2);
        assertThat(response.getErrors()).contains("Error saving document with filename: " + testUnhappyDocument.getFilename());
        assertThat(response.getErrors()).contains("Error saving document with no filename");
    }
}
