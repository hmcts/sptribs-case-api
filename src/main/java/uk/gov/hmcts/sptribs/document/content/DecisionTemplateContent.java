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

    public Map<String, Object> apply(final CaseData caseData, final Long ccdCaseReference) {

        Map<String, Object> templateContent = getCommonFields(caseData, ccdCaseReference);

        boolean anonymiseYesOrNoExists = caseData.getCicCase().getAnonymiseYesOrNo() != null;
        boolean anonymisedAppellantNameNull = caseData.getCicCase().getAnonymisedAppellantName() == null;

        if (anonymiseYesOrNoExists && caseData.getCicCase().getAnonymiseYesOrNo().equals(YesOrNo.YES)
            && anonymisedAppellantNameNull) {
            templateContent.put(SUBJECT_FULL_NAME, "");
        } else if (anonymiseYesOrNoExists && caseData.getCicCase().getAnonymiseYesOrNo().equals(YesOrNo.YES)) {
            templateContent.put(SUBJECT_FULL_NAME, caseData.getCicCase().getAnonymisedAppellantName());
        } else if (CicCaseFieldsUtil.useApplicantNameForSubject(
            caseData.getCicCase().getCaseSubcategory(), caseData.getCicCase().getApplicantFullName()
        )) {
            templateContent.put(SUBJECT_FULL_NAME, caseData.getCicCase().getApplicantFullName());
        } else {
            templateContent.put(SUBJECT_FULL_NAME, caseData.getLatestCompletedHearing().getSummary().getSubjectName());
        }

        if (ObjectUtils.isNotEmpty(caseData.getEditCicaCaseDetails().getCicaReferenceNumber())) {
            templateContent.put(CICA_REFERENCE_NUMBER, "CICA Ref: "
                    + caseData.getEditCicaCaseDetails().getCicaReferenceNumber());
        } else {
            templateContent.put(CICA_REFERENCE_NUMBER, "");
        }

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

}
