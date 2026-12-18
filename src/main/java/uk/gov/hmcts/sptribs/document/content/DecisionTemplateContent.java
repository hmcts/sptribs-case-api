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
        return apply(caseData, ccdCaseReference, false);
    }

    public Map<String, Object> apply(final CaseData caseData, final Long ccdCaseReference, boolean withoutHearing) {

        Map<String, Object> templateContent = getCommonFields(caseData, ccdCaseReference);

        boolean anonymiseYesOrNoExists = caseData.getCicCase().getAnonymiseYesOrNo() != null;
        boolean anonymisedAppellantNameNull = caseData.getCicCase().getAnonymisedAppellantName() == null;

        String subjectFullName;
        if (anonymiseYesOrNoExists && caseData.getCicCase().getAnonymiseYesOrNo().equals(YesOrNo.YES)
            && anonymisedAppellantNameNull) {
            subjectFullName = "";
        } else if (anonymiseYesOrNoExists && caseData.getCicCase().getAnonymiseYesOrNo().equals(YesOrNo.YES)) {
            subjectFullName = caseData.getCicCase().getAnonymisedAppellantName();
        } else if (CicCaseFieldsUtil.useApplicantNameForSubject(
            caseData.getCicCase().getCaseSubcategory(), caseData.getCicCase().getApplicantFullName()
        )) {
            subjectFullName = caseData.getCicCase().getApplicantFullName();
        } else if (withoutHearing) {
            subjectFullName = caseData.getCicCase().getFullName();
        } else {
            subjectFullName = caseData.getLatestCompletedHearing().getSummary().getSubjectName();
        }
        templateContent.put(SUBJECT_FULL_NAME, subjectFullName);

        String cicaReferenceNumber;
        if (ObjectUtils.isNotEmpty(caseData.getEditCicaCaseDetails().getCicaReferenceNumber())) {
            cicaReferenceNumber = "CICA Ref: " + caseData.getEditCicaCaseDetails().getCicaReferenceNumber();
        } else {
            cicaReferenceNumber = "";
        }
        templateContent.put(CICA_REFERENCE_NUMBER, cicaReferenceNumber);

        templateContent.put(DECISION_SIGNATURE, caseData.getDecisionSignature());
        templateContent.put(MAIN_CONTENT, caseData.getDecisionMainContent());

        String hearingTime;
        if (withoutHearing) {
            hearingTime = "";
        } else {
            hearingTime = caseData.getLatestCompletedHearing().getHearingTime();
        }
        templateContent.put(HEARING_TIME, hearingTime);

        String hearingVenueName;
        if (withoutHearing) {
            hearingVenueName = IN_CHAMBERS;
        } else if (caseData.getLatestCompletedHearing().getHearingFormat().equals(HearingFormat.FACE_TO_FACE)) {
            hearingVenueName = caseData.getLatestCompletedHearing().getHearingVenueNameAndAddress();
        } else {
            hearingVenueName = REMOTE;
        }
        templateContent.put(HEARING_VENUE_NAME, hearingVenueName);

        String hearingDate;
        if (withoutHearing) {
            hearingDate = caseData.getCaseIssueDecisionWithoutHearing().getDate() != null
                ? caseData.getCaseIssueDecisionWithoutHearing().getDate().format(formatter) : "";
        } else {
            hearingDate = caseData.getLatestCompletedHearing().getDate() != null
                ? caseData.getLatestCompletedHearing().getDate().format(formatter) : "";
        }
        templateContent.put(HEARING_DATE, hearingDate);

        String memberList;
        if (withoutHearing) {
            memberList = getMembers(caseData.getCaseIssueDecisionWithoutHearing());
        } else {
            memberList = getMembers(caseData.getLatestCompletedHearing().getSummary());
        }
        templateContent.put(MEMBER_LIST, memberList);

        return templateContent;
    }

}
