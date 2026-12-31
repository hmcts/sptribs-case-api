package uk.gov.hmcts.sptribs.caseworker.event.page;

import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

public class IssueDecisionWithoutHearingResult implements CcdPageConfiguration {

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueDecisionWHResult")
            .pageLabel("Decision outcome")
            .complex(CaseData::getCaseIssueDecisionWithoutHearing)
            .mandatory(CaseIssueDecisionWithoutHearing::getOutcome)
            .done();
    }
}
