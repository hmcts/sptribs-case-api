package uk.gov.hmcts.sptribs.document.content;

import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.caseworker.model.HearingSummary;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.PanelMember;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.CASE_NUMBER;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.CIC_CASE_SCHEME;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.COMMA_SPACE;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.DECISION_DATED;
import static uk.gov.hmcts.sptribs.document.content.DocmosisTemplateConstants.DIRECTION_DATED;
import static uk.gov.hmcts.sptribs.notification.FormatUtil.FILE_NAME_DATE_FORMATTER;

public final class DocmosisTemplateHelper {

    private static final String EMPTY = "";

    private DocmosisTemplateHelper() {
    }

    public static String getMembers(CaseIssueDecisionWithoutHearing decisionWithoutHearing) {
        String tribunalMember1 = decisionWithoutHearing.getTribunalMember1();
        String tribunalMember2 = decisionWithoutHearing.getTribunalMember2();

        List<String> memberNames = new ArrayList<>();
        if (StringUtils.isNotBlank(tribunalMember1)) {
            memberNames.add(tribunalMember1);
        }
        if (StringUtils.isNotBlank(tribunalMember2)) {
            memberNames.add(tribunalMember2);
        }

        if (memberNames.isEmpty()) {
            return EMPTY;
        } else {
            return "Before: " + StringUtils.join(memberNames, COMMA_SPACE);
        }
    }

    public static String getMembers(HearingSummary hearingSummary) {
        List<String> memberNames = new ArrayList<>();

        boolean judgeIsPresent = ObjectUtils.isNotEmpty(hearingSummary.getJudge())
                && ObjectUtils.isNotEmpty(hearingSummary.getJudge().getValue())
                && ObjectUtils.isNotEmpty(hearingSummary.getJudge().getValue().getLabel());

        if (judgeIsPresent) {
            memberNames.add(hearingSummary.getJudge().getValue().getLabel());
        }

        if (!CollectionUtils.isEmpty(hearingSummary.getMemberList())) {
            hearingSummary.getMemberList().remove(null);

            for (ListValue<PanelMember> panelMember : hearingSummary.getMemberList()) {
                boolean panelMemberIsPresent = ObjectUtils.isNotEmpty(panelMember.getValue())
                        && ObjectUtils.isNotEmpty(panelMember.getValue().getName())
                        && ObjectUtils.isNotEmpty(panelMember.getValue().getName().getValue())
                        && ObjectUtils.isNotEmpty(panelMember.getValue().getName().getValue().getLabel());

                if (panelMemberIsPresent) {
                    memberNames.add(panelMember.getValue().getName().getValue().getLabel());
                }
            }
        }

        if (memberNames.isEmpty()) {
            return EMPTY;
        } else {
            return "Before: " + StringUtils.join(memberNames, COMMA_SPACE);
        }
    }

    public static Map<String, Object> getCommonFields(final CaseData caseData, final Long ccdCaseReference) {

        Map<String, Object> templateContent = new HashMap<>();

        templateContent.put(DECISION_DATED, LocalDate.now().format(FILE_NAME_DATE_FORMATTER));
        templateContent.put(DIRECTION_DATED, LocalDate.now().format(FILE_NAME_DATE_FORMATTER));
        templateContent.put(CASE_NUMBER, ccdCaseReference);

        if (caseData.getCicCase() != null && caseData.getCicCase().getSchemeCic() != null) {
            templateContent.put(CIC_CASE_SCHEME, caseData.getCicCase().getSchemeCic().getLabel());
        }

        return templateContent;
    }
}
