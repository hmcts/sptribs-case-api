package uk.gov.hmcts.sptribs.document.content;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.CicCaseFieldsUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;

import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.DECISION_SIGNATURE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_DATE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_TIME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.HEARING_VENUE_NAME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.MAIN_CONTENT;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.SUBJECT_FULL_NAME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.formatter;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateHelper.getCommonFields;

/**
 * Template content for a decision issued without a hearing. The hearing date is the date the decision
 * is issued and the venue is "In chambers"; nothing is read from the latest completed hearing.
 */
@Component
@RequiredArgsConstructor
public class DecisionWithoutHearingTemplateContent {

    public static final String IN_CHAMBERS = "In chambers";

    private final Clock clock;

    public Map<String, Object> apply(final CaseData caseData, final Long ccdCaseReference) {
        final Map<String, Object> templateContent = getCommonFields(caseData, ccdCaseReference);
        final CicCase cicCase = caseData.getCicCase();

        templateContent.put(SUBJECT_FULL_NAME, getSubjectName(cicCase));
        templateContent.put(DECISION_SIGNATURE, caseData.getDecisionSignature());
        templateContent.put(MAIN_CONTENT, caseData.getDecisionMainContent());
        templateContent.put(HEARING_DATE, LocalDate.now(clock).format(formatter));
        templateContent.put(HEARING_TIME, "");
        templateContent.put(HEARING_VENUE_NAME, IN_CHAMBERS);

        return templateContent;
    }

    private String getSubjectName(CicCase cicCase) {
        if (cicCase.getAnonymiseYesOrNo() == YesOrNo.YES && cicCase.getAnonymisedAppellantName() != null) {
            return cicCase.getAnonymisedAppellantName();
        }
        if (CicCaseFieldsUtil.useApplicantNameForSubject(cicCase.getCaseSubcategory(), cicCase.getApplicantFullName())) {
            return cicCase.getApplicantFullName();
        }
        return cicCase.getFullName();
    }
}
