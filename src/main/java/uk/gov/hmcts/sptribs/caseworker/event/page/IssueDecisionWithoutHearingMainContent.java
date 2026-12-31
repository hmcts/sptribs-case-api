package uk.gov.hmcts.sptribs.caseworker.event.page;

import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;


public class IssueDecisionWithoutHearingMainContent implements CcdPageConfiguration {

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueDecisionWHMainContent")
            .pageLabel("Edit decision")
            .label("LabelIssueDecisionWithoutHearingMainContent", "")
            .pageShowConditions(PageShowConditionsUtil.issueDecisionWithoutHearingShowConditions())
            .label("LabelIssueDecisionWithoutHearingMainContentHeader",
                """
                    <hr>
                    <h3>Header</h3>
                    The header will be automatically generated. You can preview this in pdf document on the next screen.

                    <hr>
                    <h3>Main content</h3>\s
                    Enter text in the box below. This will be added into the centre of the generated decision document""")
            .complex(CaseData::getCaseIssueDecisionWithoutHearing)
            .mandatory(CaseIssueDecisionWithoutHearing::getMainContent)
            .done();
    }

}
