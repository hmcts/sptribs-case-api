package uk.gov.hmcts.sptribs.document.content;

import org.apache.commons.lang3.ObjectUtils;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.CicCaseFieldsUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.HearingFormat;

import java.util.Map;

import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.CICA_REFERENCE_NUMBER;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.DECISION_SIGNATURE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_DATE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_TIME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_VENUE_NAME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.MAIN_CONTENT;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.MEMBER_LIST;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.SUBJECT_FULL_NAME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.formatter;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateHelper.getCommonFields;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateHelper.getMembers;

@Component
public class DecisionTemplateContent {

    public static final String IN_CHAMBERS = "In chambers";
    public static final String REMOTE = "Remote";

    public Map<String, Object> apply(final CaseData caseData, final Long ccdCaseReference) {
        Map<String, Object> templateContent = getCommonFields(caseData, ccdCaseReference);
        templateContent.put(SUBJECT_FULL_NAME, getSubjectFullName(caseData, false));
        templateContent.put(CICA_REFERENCE_NUMBER, getCicaNumber(caseData));

        templateContent.put(DECISION_SIGNATURE, caseData.getDecisionSignature());
        templateContent.put(MAIN_CONTENT, caseData.getDecisionMainContent());
        templateContent.put(HEARING_TIME, caseData.getLatestCompletedHearing().getHearingTime());

        if (caseData.getLatestCompletedHearing().getHearingFormat().equals(HearingFormat.FACE_TO_FACE)) {
            templateContent.put(HEARING_VENUE_NAME,
                caseData.getLatestCompletedHearing().getHearingVenueNameAndAddress());
        } else {
            templateContent.put(HEARING_VENUE_NAME, "Remote");
        }

        templateContent.put(HEARING_DATE, caseData.getLatestCompletedHearing().getDate() != null
            ? caseData.getLatestCompletedHearing().getDate().format(formatter) : "");

        templateContent.put(MEMBER_LIST, getMembers(caseData.getLatestCompletedHearing().getSummary()));

        return templateContent;
    }

    public Map<String, Object> applyWithoutHearing(final CaseData caseData, final Long ccdCaseReference) {
        Map<String, Object> templateContent = getCommonFields(caseData, ccdCaseReference);
        templateContent.put(SUBJECT_FULL_NAME, getSubjectFullName(caseData, true));
        templateContent.put(CICA_REFERENCE_NUMBER, getCicaNumber(caseData));

        templateContent.put(DECISION_SIGNATURE, caseData.getCaseIssueDecisionWithoutHearing().getFooter());
        templateContent.put(MAIN_CONTENT, caseData.getCaseIssueDecisionWithoutHearing().getMainContent());
        templateContent.put(HEARING_VENUE_NAME, IN_CHAMBERS);
        templateContent.put(HEARING_DATE, caseData.getCaseIssueDecisionWithoutHearing().getDate() != null
            ? caseData.getCaseIssueDecisionWithoutHearing().getDate().format(formatter) : "");
        templateContent.put(MEMBER_LIST, getMembers(caseData.getCaseIssueDecisionWithoutHearing()));

        return templateContent;
    }

    private String getSubjectFullName(CaseData caseData, boolean withoutHearing) {
        boolean anonymiseYesOrNoExists = caseData.getCicCase().getAnonymiseYesOrNo() != null;
        boolean anonymisedAppellantNameNull = caseData.getCicCase().getAnonymisedAppellantName() == null;

        if (anonymiseYesOrNoExists && caseData.getCicCase().getAnonymiseYesOrNo().equals(YesOrNo.YES)
            && anonymisedAppellantNameNull) {
            return "";
        } else if (anonymiseYesOrNoExists && caseData.getCicCase().getAnonymiseYesOrNo().equals(YesOrNo.YES)) {
            return caseData.getCicCase().getAnonymisedAppellantName();
        } else if (CicCaseFieldsUtil.useApplicantNameForSubject(
            caseData.getCicCase().getCaseSubcategory(), caseData.getCicCase().getApplicantFullName()
        )) {
            return caseData.getCicCase().getApplicantFullName();
        } else if (withoutHearing) {
            return caseData.getCicCase().getFullName();
        } else {
            return caseData.getLatestCompletedHearing().getSummary().getSubjectName();
        }
    }

    private String getCicaNumber(CaseData caseData) {
        if (ObjectUtils.isNotEmpty(caseData.getEditCicaCaseDetails().getCicaReferenceNumber())) {
            return "CICA Ref: " + caseData.getEditCicaCaseDetails().getCicaReferenceNumber();
        } else {
            return "";
        }
    }
}
