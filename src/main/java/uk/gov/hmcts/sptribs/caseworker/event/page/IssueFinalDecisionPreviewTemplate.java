package uk.gov.hmcts.sptribs.caseworker.event.page;

import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

import java.util.Map;

public class IssueFinalDecisionPreviewTemplate implements CcdPageConfiguration {

    private final Map<String, String> showConditions;

    public IssueFinalDecisionPreviewTemplate(Map<String, String> showConditions) {
        this.showConditions = showConditions;
    }

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueFinalDecisionPreviewTemplate")
            .pageLabel("Final decision notice preview")
            .pageShowConditions(showConditions)
            .complex(CaseData::getCaseIssueFinalDecision)
            .readonlyWithLabel(CaseIssueFinalDecision::getFinalDecisionDraft,"Final decision notice preview")
            .label("issueFinalDecisionPreviewTemplateInfo", "If there are no changes to make, continue to the next screen.")
            .done();
    }
}
