package uk.gov.hmcts.sptribs.caseworker.event.page;

import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;


public class IssueDecisionWithoutHearingPanelMembers implements CcdPageConfiguration {

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueDecisionWHPanelMembers")
            .pageLabel("Panel members")
            .label("LabelIssueDecisionWithoutHearingPanelMembers", "")
            .pageShowConditions(PageShowConditionsUtil.issueDecisionWithoutHearingShowConditions())
            .complex(CaseData::getCaseIssueDecisionWithoutHearing)
                .mandatory(CaseIssueDecisionWithoutHearing::getTribunalMember1)
                .mandatory(CaseIssueDecisionWithoutHearing::getTribunalMember2)
            .done();
    }

}
