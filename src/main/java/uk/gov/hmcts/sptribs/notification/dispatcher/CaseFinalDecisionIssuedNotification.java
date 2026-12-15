package uk.gov.hmcts.sptribs.notification.dispatcher;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.StringUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.caseworker.model.NoticeOption;
import uk.gov.hmcts.sptribs.caseworker.util.DecisionDocumentListUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType;
import uk.gov.hmcts.sptribs.ciccase.model.NotificationParties;
import uk.gov.hmcts.sptribs.ciccase.model.NotificationResponse;
import uk.gov.hmcts.sptribs.document.DocumentUtil;
import uk.gov.hmcts.sptribs.document.model.CaseworkerCICDocument;
import uk.gov.hmcts.sptribs.notification.NotificationHelper;
import uk.gov.hmcts.sptribs.notification.NotificationServiceCIC;
import uk.gov.hmcts.sptribs.notification.PartiesNotification;
import uk.gov.hmcts.sptribs.notification.TemplateName;
import uk.gov.hmcts.sptribs.notification.model.NotificationContext;
import uk.gov.hmcts.sptribs.notification.model.NotificationRequest;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static uk.gov.hmcts.sptribs.ciccase.model.NotificationParties.SUBJECT;
import static uk.gov.hmcts.sptribs.common.CommonConstants.DASHBOARD_KEY;
import static uk.gov.hmcts.sptribs.common.CommonConstants.EMPTY_PLACEHOLDER;
import static uk.gov.hmcts.sptribs.common.CommonConstants.FINAL_DECISION_GUIDANCE;
import static uk.gov.hmcts.sptribs.common.CommonConstants.FINAL_DECISION_NOTICE;
import static uk.gov.hmcts.sptribs.notification.NotificationHelper.getNotificationParties;
import static uk.gov.hmcts.sptribs.notification.TemplateName.FINAL_DECISION_ISSUED_EMAIL;
import static uk.gov.hmcts.sptribs.notification.TemplateName.FINAL_DECISION_ISSUED_EMAIL_NEW_CD;

@Component
@Slf4j
public class CaseFinalDecisionIssuedNotification implements PartiesNotification {

    private final NotificationServiceCIC notificationService;

    private final NotificationHelper notificationHelper;

    @Value("${sptribs-frontend.dashboard-url}")
    private String citizenDashboardUrl;

    @Value("${feature.citizen-dashboard.enabled}")
    private boolean citizenDashboardEnabled;

    @Autowired
    public CaseFinalDecisionIssuedNotification(NotificationServiceCIC notificationService, NotificationHelper notificationHelper) {
        this.notificationService = notificationService;
        this.notificationHelper = notificationHelper;
    }

    @Override
    public void sendToSubject(final CaseData caseData, final String caseNumber) {
        sendToSubject(caseData, caseNumber, null);
    }

    @Override
    public String sendToSubject(final CaseData caseData,
                                final String caseNumber,
                                final Map<String, String> contextDocuments) {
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

        return PartiesNotification.correspondenceIdOf(notificationResponse);
    }

    @Override
    public void sendToRepresentative(final CaseData caseData, final String caseNumber) {
        sendToRepresentative(caseData, caseNumber, null);
    }

    @Override
    public String sendToRepresentative(final CaseData caseData,
                                       final String caseNumber,
                                       final Map<String, String> contextDocuments) {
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

        return PartiesNotification.correspondenceIdOf(notificationResponse);
    }

    @Override
    public void sendToRespondent(final CaseData caseData, final String caseNumber) {
        sendToRespondent(caseData, caseNumber, null);
    }

    @Override
    public String sendToRespondent(final CaseData caseData,
                                   final String caseNumber,
                                   final Map<String, String> contextDocuments) {
        final Map<String, Object> templateVarsRespondent = notificationHelper.getRespondentCommonVars(caseNumber, caseData);
        final CicCase cicCase = caseData.getCicCase();

        final NotificationResponse notificationResponse = sendEmailNotificationWithAttachment(caseData,
            templateVarsRespondent,
            caseData.getCicCase().getRespondentEmail(),
            FINAL_DECISION_ISSUED_EMAIL,
            caseNumber,
            Party.RESPONDENT);
        cicCase.setResNotificationResponse(notificationResponse);

        return PartiesNotification.correspondenceIdOf(notificationResponse);
    }

    @Override
    public void sendToApplicant(final CaseData caseData, final String caseNumber) {
        sendToApplicant(caseData, caseNumber, null);
    }

    @Override
    public String sendToApplicant(final CaseData caseData,
                                  final String caseNumber,
                                  final Map<String, String> contextDocuments) {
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

        return PartiesNotification.correspondenceIdOf(notificationResponse);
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

    @Override
    public Map<String, String> getUploadedDocuments(final CaseData caseData) {
        final CaseIssueFinalDecision caseIssueFinalDecision = caseData.getCaseIssueFinalDecision();

        final Map<String, String> uploadedDocuments = new HashMap<>();

        final String finalDecisionNotice = getFinalDecisionNoticeDocument(caseIssueFinalDecision);
        uploadedDocuments.put(FINAL_DECISION_NOTICE, finalDecisionNotice);

        final String finalDecisionGuidance = StringUtils.substringAfterLast(caseIssueFinalDecision
            .getFinalDecisionGuidance().getUrl(), "/");
        uploadedDocuments.put(FINAL_DECISION_GUIDANCE, finalDecisionGuidance);

        return uploadedDocuments;
    }

    private String getFinalDecisionNoticeDocument(CaseIssueFinalDecision caseIssueFinalDecision) {
        String finalDecisionNotice = EMPTY_PLACEHOLDER;
        if (caseIssueFinalDecision.getFinalDecisionNotice() == NoticeOption.UPLOAD_FROM_COMPUTER
            && ObjectUtils.isNotEmpty(caseIssueFinalDecision.getDocument())) {
            finalDecisionNotice = StringUtils.substringAfterLast(caseIssueFinalDecision
                .getDocument().getDocumentLink().getUrl(), "/");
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

    @Override
    public Set<NotificationParties> buildCorrespondenceParties(NotificationContext context) {
        CicCase cicCase = context.getCaseData().getCicCase();

        if (cicCase.getCaseSubcategory() == CaseSubcategory.FATAL
            || cicCase.getCaseSubcategory() == CaseSubcategory.MINOR) {

            return getNotificationParties(cicCase, Set.of(SUBJECT));
        }

        return getNotificationParties(cicCase);
    }
}
