package uk.gov.hmcts.sptribs.caseworker.event.page;

import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

public class IssueDecisionWithoutHearingPreviewTemplate implements CcdPageConfiguration {

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueDecisionWHPreviewTemplate")
            .pageLabel("Preview decision notice")
            .pageShowConditions(PageShowConditionsUtil.issueDecisionWithoutHearingShowConditions())
            .complex(CaseData::getCaseIssueDecisionWithoutHearing)
            .readonlyWithLabel(CaseIssueDecisionWithoutHearing::getDraft,"Decision notice preview")
            .label("issueDecisionWHPreviewTemplateInfo", "If there are no changes to make, continue to the next screen.")
            .done();
    }
}
