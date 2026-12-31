package uk.gov.hmcts.sptribs.caseworker.event.page;

import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecision;
import uk.gov.hmcts.sptribs.caseworker.util.DynamicListUtil;
import uk.gov.hmcts.sptribs.caseworker.util.EventUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

import static uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil.issueDecisionShowConditions;

public class IssueDecisionSelectTemplate implements CcdPageConfiguration {

    public static final String HIDDEN = "LabelCreateDecision=\"HIDDEN\"";

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueDecisionSelectTemplate", this::midEvent)
            .pageLabel("Select a template")
            .label("LabelCreateDecision", "")
                .pageShowConditions(issueDecisionShowConditions())
            .complex(CaseData::getCaseIssueDecision)
                .readonly(CaseIssueDecision::getIssueDecisionTemplate, HIDDEN, true)
                .done()
            .complex(CaseData::getCicCase)
                .mandatory(CicCase::getTemplateDynamicList)
                .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> midEvent(
        CaseDetails<CaseData, State> details,
        CaseDetails<CaseData, State> detailsBefore
    ) {
        CaseData caseData = details.getData();

        if (caseData.getCicCase().getTemplateDynamicList() != null) {
            DecisionTemplate selectedValue = DynamicListUtil.getEnumFromUuid(
                caseData.getCicCase().getTemplateDynamicList().getValueCode(),
                DecisionTemplate.class);
            caseData.getCaseIssueDecision().setIssueDecisionTemplate(selectedValue);
            caseData.setDecisionMainContent(EventUtil.getMainContent(selectedValue));
        }

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .build();
    }

}
