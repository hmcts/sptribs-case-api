package uk.gov.hmcts.sptribs.notification.dispatcher;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.ccd.document.am.model.Classification;
import uk.gov.hmcts.reform.ccd.document.am.model.DocumentUploadRequest;
import uk.gov.hmcts.reform.ccd.document.am.util.InMemoryMultipartFile;
import uk.gov.hmcts.reform.pdf.service.client.PDFServiceClient;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.caseworker.model.NoticeOption;
import uk.gov.hmcts.sptribs.caseworker.util.DecisionDocumentListUtil;
import uk.gov.hmcts.sptribs.cdam.model.UploadResponse;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType;
import uk.gov.hmcts.sptribs.ciccase.model.NotificationResponse;
import uk.gov.hmcts.sptribs.common.ccd.CcdCaseType;
import uk.gov.hmcts.sptribs.common.ccd.CcdJurisdiction;
import uk.gov.hmcts.sptribs.document.DocumentUtil;
import uk.gov.hmcts.sptribs.document.model.CaseworkerCICDocument;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;
import uk.gov.hmcts.sptribs.notification.NotificationHelper;
import uk.gov.hmcts.sptribs.notification.NotificationServiceCIC;
import uk.gov.hmcts.sptribs.notification.PartiesNotification;
import uk.gov.hmcts.sptribs.notification.TemplateName;
import uk.gov.hmcts.sptribs.notification.model.NotificationRequest;
import uk.gov.hmcts.sptribs.notification.model.Party;
import uk.gov.hmcts.sptribs.services.cdam.CaseDocumentClientApi;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static java.util.Collections.singletonList;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static uk.gov.hmcts.sptribs.common.CommonConstants.DASHBOARD_KEY;
import static uk.gov.hmcts.sptribs.common.CommonConstants.EMPTY_PLACEHOLDER;
import static uk.gov.hmcts.sptribs.common.CommonConstants.FINAL_DECISION_GUIDANCE;
import static uk.gov.hmcts.sptribs.common.CommonConstants.FINAL_DECISION_NOTICE;
import static uk.gov.hmcts.sptribs.notification.TemplateName.FINAL_DECISION_ISSUED_EMAIL;
import static uk.gov.hmcts.sptribs.notification.TemplateName.FINAL_DECISION_ISSUED_EMAIL_NEW_CD;

@Component
@Slf4j
@RequiredArgsConstructor
public class CaseFinalDecisionIssuedNotification implements PartiesNotification {

    private final NotificationServiceCIC notificationService;

    private final NotificationHelper notificationHelper;

    private final PDFServiceClient pdfServiceClient;
    private final CaseDocumentClientApi caseDocumentClientApi;
    private final DocumentsService documentsService;
    private final AuthTokenGenerator authTokenGenerator;
    private final HttpServletRequest request;

    @Value("${sptribs-frontend.dashboard-url}")
    private String citizenDashboardUrl;

    @Value("${feature.citizen-dashboard.enabled}")
    private boolean citizenDashboardEnabled;

//    @Autowired
//    public CaseFinalDecisionIssuedNotification(NotificationServiceCIC notificationService, NotificationHelper notificationHelper) {
//        this.notificationService = notificationService;
//        this.notificationHelper = notificationHelper;
//    }

    @Override
    public void sendToSubject(final CaseData caseData, final String caseNumber) {
        final CicCase cicCase = caseData.getCicCase();
        final Map<String, Object> templateVarsSubject = notificationHelper.getSubjectCommonVars(caseNumber, caseData);
        final NotificationResponse notificationResponse;
        if (cicCase.getContactPreferenceType() == ContactPreferenceType.EMAIL) {
            addDashboardLink(templateVarsSubject);
            notificationResponse = sendEmailNotificationWithAttachment(caseData,
                templateVarsSubject,
                cicCase.getEmail(),
                getTemplateName(),
                caseNumber,
                Party.SUBJECT);
        } else {
            notificationHelper.addAddressTemplateVars(cicCase.getAddress(), templateVarsSubject);
            notificationResponse = sendLetterNotification(templateVarsSubject, caseNumber);
        }

        cicCase.setSubjectNotifyList(notificationResponse);
    }

    @Override
    public void sendToRepresentative(final CaseData caseData, final String caseNumber) {
        final CicCase cicCase = caseData.getCicCase();
        final Map<String, Object> templateVarsRepresentative = notificationHelper.getRepresentativeCommonVars(caseNumber, caseData);

        NotificationResponse notificationResponse;
        if (cicCase.getRepresentativeContactDetailsPreference() == ContactPreferenceType.EMAIL) {
            addDashboardLink(templateVarsRepresentative);
            notificationResponse = sendEmailNotificationWithAttachment(caseData,
                templateVarsRepresentative,
                cicCase.getRepresentativeEmailAddress(),
                getTemplateName(),
                caseNumber,
                Party.REPRESENTATIVE);
        } else {
            notificationHelper.addAddressTemplateVars(cicCase.getRepresentativeAddress(), templateVarsRepresentative);
            notificationResponse = sendLetterNotification(templateVarsRepresentative, caseNumber);
        }

        cicCase.setRepNotificationResponse(notificationResponse);
    }

    @Override
    public void sendToRespondent(final CaseData caseData, final String caseNumber) {
        final Map<String, Object> templateVarsRespondent = notificationHelper.getRespondentCommonVars(caseNumber, caseData);
        final CicCase cicCase = caseData.getCicCase();

        final NotificationResponse notificationResponse = sendEmailNotificationWithAttachment(caseData,
            templateVarsRespondent,
            caseData.getCicCase().getRespondentEmail(),
            FINAL_DECISION_ISSUED_EMAIL,
            caseNumber,
            Party.RESPONDENT);
        cicCase.setResNotificationResponse(notificationResponse);
    }

    @Override
    public void sendToApplicant(final CaseData caseData, final String caseNumber) {
        final CicCase cicCase = caseData.getCicCase();
        final Map<String, Object> templateVars = notificationHelper.getApplicantCommonVars(caseNumber, caseData);

        final NotificationResponse notificationResponse;
        if (cicCase.getContactPreferenceType() == ContactPreferenceType.EMAIL) {
            addDashboardLink(templateVars);
            notificationResponse = sendEmailNotificationWithAttachment(caseData,
                templateVars,
                cicCase.getApplicantEmailAddress(),
                getTemplateName(),
                caseNumber,
                Party.APPLICANT);
        } else {
            notificationHelper.addAddressTemplateVars(cicCase.getApplicantAddress(), templateVars);
            notificationResponse = sendLetterNotification(templateVars, caseNumber);
        }

        cicCase.setSubjectNotifyList(notificationResponse);
    }

    private NotificationResponse sendEmailNotificationWithAttachment(
        CaseData caseData,
        final Map<String, Object> templateVars,
        String toEmail,
        TemplateName templateName,
        String caseReferenceNumber,
        Party receivingParty
    ) {
        final NotificationRequest request = notificationHelper.buildEmailNotificationRequest(toEmail,
            true,
            getUploadedDocuments(caseData),
            templateVars,
            templateName);
        return notificationService.sendEmail(request, getFinalDecisionDocumentsAttachments(caseData), caseReferenceNumber, receivingParty);
    }

    private NotificationResponse sendLetterNotification(Map<String, Object> templateVarsLetter, String caseReferenceNumber) {
        final NotificationRequest letterRequest = notificationHelper.buildLetterNotificationRequest(
            templateVarsLetter,
            TemplateName.FINAL_DECISION_ISSUED_POST);
        return notificationService.sendLetter(letterRequest, caseReferenceNumber);
    }

    private Map<String, String> getUploadedDocuments(CaseData caseData) {
        final CaseIssueFinalDecision caseIssueFinalDecision = caseData.getCaseIssueFinalDecision();

        final Map<String, String> uploadedDocuments = new HashMap<>();

        final String finalDecisionNotice = getFinalDecisionNoticeDocumentUrl(caseIssueFinalDecision);
        log.info("Final decision notice URL: {}", finalDecisionNotice);

        final String finalDecisionGuidance = caseIssueFinalDecision.getFinalDecisionGuidance().getUrl();
        String finalDecisionGuidanceUUID = StringUtils.substringAfterLast(finalDecisionGuidance, "/");
        log.info("Final decision guidance URL: {}", finalDecisionGuidance);

        log.info("Final decision draft filename: {}", caseIssueFinalDecision.getFinalDecisionDraft().getFilename());

        String baseName = caseIssueFinalDecision.getFinalDecisionDraft().getFilename()
            .replace(".pdf", "");

        Document appendedFinalDecisionDocument = upload(appendGuidanceDocumentToFinalDecision(finalDecisionGuidance, finalDecisionNotice),
            baseName);

        String appendedFinalDecisionDocumentUUID = StringUtils.substringAfterLast(appendedFinalDecisionDocument.getUrl(), "/");

        log.info("UUID APPENDED: {}", appendedFinalDecisionDocumentUUID);

        uploadedDocuments.put(FINAL_DECISION_NOTICE, appendedFinalDecisionDocumentUUID);
        uploadedDocuments.put(FINAL_DECISION_GUIDANCE, finalDecisionGuidanceUUID);

        return uploadedDocuments;
    }

    private byte[] downloadDocument(String binaryUrl) {

        String documentId = binaryUrl
            .replace("/binary", "")
            .substring(binaryUrl.replace("/binary", "").lastIndexOf("/") + 1);

        log.info("Downloading document with ID: {}", documentId);

        ResponseEntity<byte[]> response = caseDocumentClientApi.getDocumentBinary(
            request.getHeader(AUTHORIZATION),
            authTokenGenerator.generate(),
            UUID.fromString(documentId)
        );

        return response.getBody();
    }

    private byte[] appendGuidanceDocumentToFinalDecision(String guidanceDocumentUrl,
                                                                         String finalDecisionDocumentUrl) {
        try {
            PDDocument finalDecisionDocument = Loader.loadPDF(downloadDocument(finalDecisionDocumentUrl));
            PDDocument guidanceDocument = Loader.loadPDF(downloadDocument(guidanceDocumentUrl));

            PDFMergerUtility combinedDecisionDocument = new PDFMergerUtility();

            combinedDecisionDocument.appendDocument(finalDecisionDocument, guidanceDocument);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

            finalDecisionDocument.save(outputStream);
            finalDecisionDocument.close();
            guidanceDocument.close();

            return outputStream.toByteArray();

        } catch (IOException e) {
            log.info("ERROR APPENDING DOCUMENT {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    private Document upload(byte[] pdf, String fileName) {
        String serviceToken = authTokenGenerator.generate();
        String authorizationHeader = request.getHeader(AUTHORIZATION);

        UploadResponse response = caseDocumentClientApi.uploadDocuments(
            authorizationHeader,
            serviceToken,
            buildUploadRequest(pdf, fileName)
        );
        return toCcdDocument(response, fileName);
    }

    private DocumentUploadRequest buildUploadRequest(byte[] pdf, String fileName) {
        String pdfFileName = fileName.endsWith(".pdf") ? fileName : fileName + ".pdf";

        log.info("Uploading document with filename: {}", pdfFileName);
        final InMemoryMultipartFile inMemoryMultipartFile = new InMemoryMultipartFile(pdfFileName, pdf);


        return new DocumentUploadRequest(
            Classification.RESTRICTED.toString(),
            "CriminalInjuriesCompensation",
            "ST_CIC",
            singletonList(inMemoryMultipartFile)
        );
    }

    private Document toCcdDocument(UploadResponse response, String filename) {
        if (response == null || response.getDocuments() == null || response.getDocuments().isEmpty()) {
            throw invalidUploadResponse();
        }

        uk.gov.hmcts.sptribs.cdam.model.Document uploaded = response.getDocuments().getFirst();
        if (uploaded == null
            || uploaded.links == null
            || uploaded.links.self == null
            || uploaded.links.binary == null
            || org.apache.commons.lang3.StringUtils.isBlank(uploaded.links.self.href)
            || org.apache.commons.lang3.StringUtils.isBlank(uploaded.links.binary.href)) {
            throw invalidUploadResponse();
        }

        return Document.builder()
            .filename(filename)
            .url(uploaded.links.self.href)
            .binaryUrl(uploaded.links.binary.href)
            .build();
    }

    private IllegalStateException invalidUploadResponse() {
        return new IllegalStateException("CDAM returned an incomplete appended final decision document");
    }

    private String getFinalDecisionNoticeDocumentUrl(CaseIssueFinalDecision caseIssueFinalDecision) {
        String finalDecisionNotice = EMPTY_PLACEHOLDER;
        if (caseIssueFinalDecision.getFinalDecisionNotice() == NoticeOption.UPLOAD_FROM_COMPUTER
            && ObjectUtils.isNotEmpty(caseIssueFinalDecision.getDocument())) {
            finalDecisionNotice = caseIssueFinalDecision.getFinalDecisionDraft().getBinaryUrl();
        } else if (caseIssueFinalDecision.getFinalDecisionNotice() == NoticeOption.CREATE_FROM_TEMPLATE
            && caseIssueFinalDecision.getFinalDecisionDraft() != null) {
            finalDecisionNotice = StringUtils.substringAfterLast(caseIssueFinalDecision.getFinalDecisionDraft().getUrl(), "/");
        }

        return finalDecisionNotice;
    }

    private List<CaseworkerCICDocument> getFinalDecisionDocumentsAttachments(CaseData caseData) {
        CaseIssueFinalDecision caseIssueFinalDecision = caseData.getCaseIssueFinalDecision();
        List<CaseworkerCICDocument> finalDecisionDocuments = DecisionDocumentListUtil.getFinalDecisionDocs(caseData);
        List<String> uuids = new ArrayList<>();
        if (NoticeOption.UPLOAD_FROM_COMPUTER.equals(caseIssueFinalDecision.getFinalDecisionNotice())
            && caseIssueFinalDecision.getDocument() != null) {
            uuids.add(DocumentUtil.getDocumentUuidFromOrderDecisionUploadDocument(caseIssueFinalDecision.getDocument()));
        } else if (NoticeOption.CREATE_FROM_TEMPLATE.equals(caseIssueFinalDecision.getFinalDecisionNotice())
            && caseIssueFinalDecision.getFinalDecisionDraft() != null) {
            uuids.add(DocumentUtil.getUuid(caseIssueFinalDecision.getFinalDecisionDraft()));
        }
        List<CaseworkerCICDocument> filteredList = new ArrayList<>(finalDecisionDocuments.stream()
            .filter(doc -> uuids.stream().anyMatch(uuid -> DocumentUtil.getDocumentUuidFromCaseworkerCICDocument(doc).contains(uuid)))
            .toList());
        CaseworkerCICDocument guidanceDocument = CaseworkerCICDocument.builder()
            .documentLink(caseIssueFinalDecision.getFinalDecisionGuidance())
            .build();
        filteredList.add(guidanceDocument);

        log.info("UUIDS FROM FDD Attachments {}", uuids.toArray());
        return filteredList;
    }

    private TemplateName getTemplateName() {
        return citizenDashboardEnabled ? FINAL_DECISION_ISSUED_EMAIL_NEW_CD : FINAL_DECISION_ISSUED_EMAIL;
    }

    private void addDashboardLink(Map<String, Object> templateVars) {
        if (citizenDashboardEnabled) {
            templateVars.put(DASHBOARD_KEY, citizenDashboardUrl);
        }
    }
}
