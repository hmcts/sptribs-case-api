package uk.gov.hmcts.sptribs.common.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.env.Environment;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import uk.gov.hmcts.ccd.sdk.type.AddressGlobalUK;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.ccd.sdk.type.DynamicList;
import uk.gov.hmcts.ccd.sdk.type.DynamicListElement;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;
import uk.gov.hmcts.sptribs.notification.NotificationServiceCIC;
import uk.gov.hmcts.sptribs.notification.dispatcher.CaseFinalDecisionIssuedNotification;
import uk.gov.hmcts.sptribs.notification.model.NotificationRequest;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static uk.gov.hmcts.sptribs.caseworker.model.NoticeOption.CREATE_FROM_TEMPLATE;
import static uk.gov.hmcts.sptribs.caseworker.model.NoticeOption.UPLOAD_FROM_COMPUTER;
import static uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType.EMAIL;
import static uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType.POST;
import static uk.gov.hmcts.sptribs.common.CommonConstants.ADDRESS_LINE_1;
import static uk.gov.hmcts.sptribs.common.CommonConstants.ADDRESS_LINE_7;
import static uk.gov.hmcts.sptribs.common.CommonConstants.CIC_CASE_NUMBER;
import static uk.gov.hmcts.sptribs.common.CommonConstants.CIC_CASE_SUBJECT_NAME;
import static uk.gov.hmcts.sptribs.common.CommonConstants.CONTACT_NAME;
import static uk.gov.hmcts.sptribs.common.CommonConstants.DASHBOARD_KEY;
import static uk.gov.hmcts.sptribs.common.CommonConstants.FINAL_DECISION_GUIDANCE;
import static uk.gov.hmcts.sptribs.common.CommonConstants.FINAL_DECISION_NOTICE;
import static uk.gov.hmcts.sptribs.common.CommonConstants.TRIBUNAL_NAME;
import static uk.gov.hmcts.sptribs.common.ccd.CcdCaseType.CIC;
import static uk.gov.hmcts.sptribs.notification.TemplateName.FINAL_DECISION_ISSUED_EMAIL;
import static uk.gov.hmcts.sptribs.notification.TemplateName.FINAL_DECISION_ISSUED_EMAIL_NEW_CD;
import static uk.gov.hmcts.sptribs.notification.TemplateName.FINAL_DECISION_ISSUED_POST;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;

@ExtendWith({SpringExtension.class, MockitoExtension.class})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
public class CaseFinalDecisionIssuedNotificationIT {

    @MockitoBean
    private NotificationServiceCIC notificationServiceCIC;

    @Autowired
    private CaseFinalDecisionIssuedNotification caseFinalDecisionIssuedNotification;

    @Autowired
    private Environment environment;

    @Captor
    ArgumentCaptor<NotificationRequest> notificationRequestCaptor;

    @Test
    void dashboardFeaturePropertyExplicitlyConfigured() {
        assertThat(
            environment.getProperty("feature.citizen-dashboard.enabled"))
            .as("feature.citizen-dashboard.enabled must be set in application-integration.yaml")
            .isNotNull();
    }

    @Nested
    class WhenCitizenDashboardDisabled {

        @Autowired
        Environment environment;

        @BeforeEach
        void onlyRunWhenDisabled() {
            assumeFalse(environment.getProperty("feature.citizen-dashboard.enabled",
                            Boolean.class, false),
                "Skipping: feature.citizen-dashboard.enabled is currently true");
        }

        @Test
        void shouldSendEmailToSubject() throws Exception {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .contactPreferenceType(EMAIL)
                    .fullName("Subject Name")
                    .email("subject@email.com")
                    .build())
                .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                    .finalDecisionNotice(CREATE_FROM_TEMPLATE)
                    .finalDecisionGuidance(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/b7377096-880b-4dab-b9f9-97bd62f14589")
                        .filename("DRAFT :Order--[null]--29-11-2022 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/b7377096-880b-4dab-b9f9-97bd62f14589/binary")
                        .categoryId("TD")
                        .build())
                    .finalDecisionDraft(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982")
                        .filename("DRAFT :Order--[null]--09-05-2024 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982/binary")
                        .categoryId("TD")
                        .build())
                    .build()
                )
                .build();

            caseFinalDecisionIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC)
                .sendEmail(notificationRequestCaptor.capture(), anyList(),
                        eq(TEST_CASE_ID.toString()), eq(Party.SUBJECT));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.isHasFileAttachments()).isTrue();
            assertThat(notificationRequest.getDestinationAddress())
                .isEqualTo("subject@email.com");
            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_EMAIL);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Subject Name"
                ))
                .doesNotContainKey(DASHBOARD_KEY);
            assertThat(notificationRequest.getTemplateDocumentVars())
                .isEqualTo(Map.of(
                    FINAL_DECISION_NOTICE, "0ebad3a7-223e-4185-b8ce-ccb50a87e982",
                    FINAL_DECISION_GUIDANCE, "b7377096-880b-4dab-b9f9-97bd62f14589"
                ));
        }

        @Test
        void shouldSendLetterToSubject() throws Exception {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .contactPreferenceType(POST)
                    .fullName("Subject Name")
                    .address(AddressGlobalUK.builder()
                        .addressLine1("10 Buckingham Palace")
                        .postCode("W1 1BW")
                        .build()
                    )
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build())
                .build();

            caseFinalDecisionIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC).sendLetter(notificationRequestCaptor.capture(), eq(TEST_CASE_ID.toString()));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_POST);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Subject Name",
                    ADDRESS_LINE_1, "10 Buckingham Palace",
                    ADDRESS_LINE_7, "W1 1BW"
                ));
        }

        @Test
        void shouldSendEmailToRepresentative() {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .fullName("Subject Name")
                    .representativeContactDetailsPreference(EMAIL)
                    .representativeFullName("Representative Name")
                    .representativeEmailAddress("representative@email.com")
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build())
                .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                    .finalDecisionNotice(UPLOAD_FROM_COMPUTER)
                    .document(OrderDecisionUploadCICDocument.builder()
                        .documentLink(Document.builder()
                            .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982")
                            .filename("DRAFT :Order--[null]--09-05-2024 15:11:08.pdf")
                            .binaryUrl(
                                "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                        + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982/binary")
                            .categoryId("TD")
                            .build())
                        .build())
                    .finalDecisionGuidance(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/b7377096-880b-4dab-b9f9-97bd62f14589")
                        .filename("DRAFT :Order--[null]--29-11-2022 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/b7377096-880b-4dab-b9f9-97bd62f14589/binary")
                        .categoryId("TD")
                        .build())
                    .build()
                )
                .build();

            caseFinalDecisionIssuedNotification.sendToRepresentative(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC)
                .sendEmail(notificationRequestCaptor.capture(), anyList(),
                        eq(TEST_CASE_ID.toString()), eq(Party.REPRESENTATIVE));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.isHasFileAttachments()).isTrue();
            assertThat(notificationRequest.getDestinationAddress())
                .isEqualTo("representative@email.com");
            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_EMAIL);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Representative Name"
                ))
                .doesNotContainKey(DASHBOARD_KEY);
            assertThat(notificationRequest.getTemplateDocumentVars())
                .isEqualTo(Map.of(
                    FINAL_DECISION_NOTICE, "0ebad3a7-223e-4185-b8ce-ccb50a87e982",
                    FINAL_DECISION_GUIDANCE, "b7377096-880b-4dab-b9f9-97bd62f14589"
                ));
        }

        @Test
        void shouldSendLetterToRepresentative() {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .fullName("Subject Name")
                    .representativeContactDetailsPreference(POST)
                    .representativeFullName("Representative Name")
                    .representativeEmailAddress("representative@email.com")
                    .representativeAddress(AddressGlobalUK.builder()
                        .addressLine1("10 Buckingham Palace")
                        .postCode("W1 1BW")
                        .build()
                    )
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build())
                .build();

            caseFinalDecisionIssuedNotification.sendToRepresentative(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC).sendLetter(notificationRequestCaptor.capture(), eq(TEST_CASE_ID.toString()));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_POST);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Representative Name",
                    ADDRESS_LINE_1, "10 Buckingham Palace",
                    ADDRESS_LINE_7, "W1 1BW"
                ));
        }

        @Test
        void shouldSendEmailToRespondent() {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .fullName("Subject Name")
                    .respondentName("Respondent Name")
                    .respondentEmail("respondent@email.com")
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build()
                )
                .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                    .finalDecisionNotice(CREATE_FROM_TEMPLATE)
                    .finalDecisionGuidance(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/b7377096-880b-4dab-b9f9-97bd62f14589")
                        .filename("DRAFT :Order--[null]--29-11-2022 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/b7377096-880b-4dab-b9f9-97bd62f14589/binary")
                        .categoryId("TD")
                        .build())
                    .finalDecisionDraft(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982")
                        .filename("DRAFT :Order--[null]--09-05-2024 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982/binary")
                        .categoryId("TD")
                        .build())
                    .build()
                )
                .build();

            caseFinalDecisionIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC)
                .sendEmail(notificationRequestCaptor.capture(), anyList(),
                        eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT));


            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.isHasFileAttachments()).isTrue();
            assertThat(notificationRequest.getDestinationAddress())
                .isEqualTo("respondent@email.com");
            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_EMAIL);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Respondent Name"
                ))
                .doesNotContainKey(DASHBOARD_KEY);
            assertThat(notificationRequest.getTemplateDocumentVars())
                .isEqualTo(Map.of(
                    FINAL_DECISION_NOTICE, "0ebad3a7-223e-4185-b8ce-ccb50a87e982",
                    FINAL_DECISION_GUIDANCE, "b7377096-880b-4dab-b9f9-97bd62f14589"
                ));
        }

        @Test
        void shouldSendEmailToApplicant() {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .contactPreferenceType(EMAIL)
                    .fullName("Subject Name")
                    .applicantFullName("Applicant Name")
                    .applicantEmailAddress("applicant@email.com")
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build()
                )
                .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                    .finalDecisionNotice(CREATE_FROM_TEMPLATE)
                    .finalDecisionGuidance(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/b7377096-880b-4dab-b9f9-97bd62f14589")
                        .filename("DRAFT :Order--[null]--29-11-2022 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/b7377096-880b-4dab-b9f9-97bd62f14589/binary")
                        .categoryId("TD")
                        .build())
                    .finalDecisionDraft(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982")
                        .filename("DRAFT :Order--[null]--09-05-2024 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982/binary")
                        .categoryId("TD")
                        .build())
                    .build()
                )
                .build();

            caseFinalDecisionIssuedNotification.sendToApplicant(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC)
                .sendEmail(notificationRequestCaptor.capture(), anyList(),
                        eq(TEST_CASE_ID.toString()), eq(Party.APPLICANT));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.isHasFileAttachments()).isTrue();
            assertThat(notificationRequest.getDestinationAddress())
                .isEqualTo("applicant@email.com");
            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_EMAIL);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Applicant Name"
                ))
                .doesNotContainKey(DASHBOARD_KEY);
            assertThat(notificationRequest.getTemplateDocumentVars())
                .isEqualTo(Map.of(
                    FINAL_DECISION_NOTICE, "0ebad3a7-223e-4185-b8ce-ccb50a87e982",
                    FINAL_DECISION_GUIDANCE, "b7377096-880b-4dab-b9f9-97bd62f14589"
                ));
        }

        @Test
        void shouldSendLetterToApplicant() {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .fullName("Subject Name")
                    .applicantFullName("Applicant Name")
                    .applicantEmailAddress("applicant@email.com")
                    .applicantAddress(AddressGlobalUK.builder()
                        .addressLine1("10 Buckingham Palace")
                        .postCode("W1 1BW")
                        .build()
                    )
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build())
                .build();

            caseFinalDecisionIssuedNotification.sendToApplicant(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC).sendLetter(notificationRequestCaptor.capture(), eq(TEST_CASE_ID.toString()));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_POST);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Applicant Name",
                    ADDRESS_LINE_1, "10 Buckingham Palace",
                    ADDRESS_LINE_7, "W1 1BW"
                ));
        }
    }

    @Nested
    class WhenCitizenDashboardEnabled {

        @Autowired
        Environment environment;

        @BeforeEach
        void onlyRunWhenEnabled() {
            assumeTrue(environment.getProperty("feature.citizen-dashboard.enabled",
                            Boolean.class, false),
                "Skipping: feature.citizen-dashboard.enabled is currently false");
        }

        @Test
        void shouldSendEmailToSubject() throws Exception {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .contactPreferenceType(EMAIL)
                    .fullName("Subject Name")
                    .email("subject@email.com")
                    .build())
                .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                    .finalDecisionNotice(CREATE_FROM_TEMPLATE)
                    .finalDecisionGuidance(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/b7377096-880b-4dab-b9f9-97bd62f14589")
                        .filename("DRAFT :Order--[null]--29-11-2022 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/b7377096-880b-4dab-b9f9-97bd62f14589/binary")
                        .categoryId("TD")
                        .build())
                    .finalDecisionDraft(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982")
                        .filename("DRAFT :Order--[null]--09-05-2024 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982/binary")
                        .categoryId("TD")
                        .build())
                    .build()
                )
                .build();

            caseFinalDecisionIssuedNotification.sendToSubject(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC).sendEmail(notificationRequestCaptor.capture(), anyList(),
                    eq(TEST_CASE_ID.toString()), eq(Party.SUBJECT));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.isHasFileAttachments()).isTrue();
            assertThat(notificationRequest.getDestinationAddress())
                .isEqualTo("subject@email.com");
            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_EMAIL_NEW_CD);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Subject Name"
                ))
                .containsKey(DASHBOARD_KEY);
            assertThat(notificationRequest.getTemplateDocumentVars())
                .isEqualTo(Map.of(
                    FINAL_DECISION_NOTICE, "0ebad3a7-223e-4185-b8ce-ccb50a87e982",
                    FINAL_DECISION_GUIDANCE, "b7377096-880b-4dab-b9f9-97bd62f14589"
                ));
        }

        @Test
        void shouldSendEmailToRepresentative() {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .fullName("Subject Name")
                    .representativeContactDetailsPreference(EMAIL)
                    .representativeFullName("Representative Name")
                    .representativeEmailAddress("representative@email.com")
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build())
                .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                    .finalDecisionNotice(UPLOAD_FROM_COMPUTER)
                    .document(OrderDecisionUploadCICDocument.builder()
                        .documentLink(Document.builder()
                            .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982")
                            .filename("DRAFT :Order--[null]--09-05-2024 15:11:08.pdf")
                            .binaryUrl(
                                "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                        + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982/binary")
                            .categoryId("TD")
                            .build())
                        .build())
                    .finalDecisionGuidance(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/b7377096-880b-4dab-b9f9-97bd62f14589")
                        .filename("DRAFT :Order--[null]--29-11-2022 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/b7377096-880b-4dab-b9f9-97bd62f14589/binary")
                        .categoryId("TD")
                        .build())
                    .build()
                )
                .build();

            caseFinalDecisionIssuedNotification.sendToRepresentative(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC).sendEmail(notificationRequestCaptor.capture(), anyList(),
                    eq(TEST_CASE_ID.toString()), eq(Party.REPRESENTATIVE));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.isHasFileAttachments()).isTrue();
            assertThat(notificationRequest.getDestinationAddress())
                .isEqualTo("representative@email.com");
            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_EMAIL_NEW_CD);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Representative Name"
                ))
                .containsKey(DASHBOARD_KEY);
            assertThat(notificationRequest.getTemplateDocumentVars())
                .isEqualTo(Map.of(
                    FINAL_DECISION_NOTICE, "0ebad3a7-223e-4185-b8ce-ccb50a87e982",
                    FINAL_DECISION_GUIDANCE, "b7377096-880b-4dab-b9f9-97bd62f14589"
                ));
        }

        @Test
        void shouldSendEmailToRespondent() {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .fullName("Subject Name")
                    .respondentName("Respondent Name")
                    .respondentEmail("respondent@email.com")
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build()
                )
                .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                    .finalDecisionNotice(CREATE_FROM_TEMPLATE)
                    .finalDecisionGuidance(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/b7377096-880b-4dab-b9f9-97bd62f14589")
                        .filename("DRAFT :Order--[null]--29-11-2022 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/b7377096-880b-4dab-b9f9-97bd62f14589/binary")
                        .categoryId("TD")
                        .build())
                    .finalDecisionDraft(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982")
                        .filename("DRAFT :Order--[null]--09-05-2024 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982/binary")
                        .categoryId("TD")
                        .build())
                    .build()
                )
                .build();

            caseFinalDecisionIssuedNotification.sendToRespondent(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC).sendEmail(notificationRequestCaptor.capture(), anyList(),
                    eq(TEST_CASE_ID.toString()), eq(Party.RESPONDENT));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.isHasFileAttachments()).isTrue();
            assertThat(notificationRequest.getDestinationAddress())
                .isEqualTo("respondent@email.com");
            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_EMAIL);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Respondent Name"
                ))
                .doesNotContainKey(DASHBOARD_KEY);
            assertThat(notificationRequest.getTemplateDocumentVars())
                .isEqualTo(Map.of(
                    FINAL_DECISION_NOTICE, "0ebad3a7-223e-4185-b8ce-ccb50a87e982",
                    FINAL_DECISION_GUIDANCE, "b7377096-880b-4dab-b9f9-97bd62f14589"
                ));
        }

        @Test
        void shouldSendEmailToApplicant() {
            final CaseData data = CaseData.builder()
                .cicCase(CicCase.builder()
                    .contactPreferenceType(EMAIL)
                    .fullName("Subject Name")
                    .applicantFullName("Applicant Name")
                    .applicantEmailAddress("applicant@email.com")
                    .hearingList(
                        DynamicList.builder()
                            .value(
                                DynamicListElement.builder()
                                    .label("1 - Final - 21 Apr 2021 10:00")
                                    .build()
                            ).build()
                    )
                    .build()
                )
                .caseIssueFinalDecision(CaseIssueFinalDecision.builder()
                    .finalDecisionNotice(CREATE_FROM_TEMPLATE)
                    .finalDecisionGuidance(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/b7377096-880b-4dab-b9f9-97bd62f14589")
                        .filename("DRAFT :Order--[null]--29-11-2022 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/b7377096-880b-4dab-b9f9-97bd62f14589/binary")
                        .categoryId("TD")
                        .build())
                    .finalDecisionDraft(Document.builder()
                        .url("http://dm-store-aat.service.core-compute-aat.internal/documents"
                                + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982")
                        .filename("DRAFT :Order--[null]--09-05-2024 15:11:08.pdf")
                        .binaryUrl(
                            "http://dm-store-aat.service.core-compute-aat.internal/documents"
                                    + "/0ebad3a7-223e-4185-b8ce-ccb50a87e982/binary")
                        .categoryId("TD")
                        .build())
                    .build()
                )
                .build();

            caseFinalDecisionIssuedNotification.sendToApplicant(data, TEST_CASE_ID.toString());

            verify(notificationServiceCIC).sendEmail(notificationRequestCaptor.capture(), anyList(),
                    eq(TEST_CASE_ID.toString()), eq(Party.APPLICANT));

            NotificationRequest notificationRequest = notificationRequestCaptor.getValue();

            assertThat(notificationRequest.isHasFileAttachments()).isTrue();
            assertThat(notificationRequest.getDestinationAddress())
                .isEqualTo("applicant@email.com");
            assertThat(notificationRequest.getTemplate())
                .isEqualTo(FINAL_DECISION_ISSUED_EMAIL_NEW_CD);
            assertThat(notificationRequest.getTemplateVars())
                .containsAllEntriesOf(Map.of(
                    TRIBUNAL_NAME, CIC,
                    CIC_CASE_NUMBER, TEST_CASE_ID.toString(),
                    CIC_CASE_SUBJECT_NAME, "Subject Name",
                    CONTACT_NAME, "Applicant Name"
                ))
                .containsKey(DASHBOARD_KEY);
            assertThat(notificationRequest.getTemplateDocumentVars())
                .isEqualTo(Map.of(
                    FINAL_DECISION_NOTICE, "0ebad3a7-223e-4185-b8ce-ccb50a87e982",
                    FINAL_DECISION_GUIDANCE, "b7377096-880b-4dab-b9f9-97bd62f14589"
                ));
        }
    }
}
