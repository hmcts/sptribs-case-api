package uk.gov.hmcts.sptribs.caseworker.event.page;

import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

public class IssueDecisionWithoutHearingNotice implements CcdPageConfiguration {

    @Override
    public void addTo(PageBuilder pageBuilder) {

        pageBuilder.page("issueDecisionWHNotice")
            .pageLabel("Create a decision notice for a decision without a hearing")
            .complex(CaseData::getCaseIssueDecisionWithoutHearing)
            .mandatory(CaseIssueDecisionWithoutHearing::getNoticeOption)
            .label("selectIssueNoticeOptionMessage", """
               The decision annex is automatically included via the
               notification  – you do not need to attach it.


               """)
            .done();
    }
}
