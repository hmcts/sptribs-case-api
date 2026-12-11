package uk.gov.hmcts.sptribs.caseworker.event.page;

import lombok.extern.slf4j.Slf4j;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.caseworker.util.EventUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

import java.util.Map;


@Slf4j
public class IssueFinalDecisionSelectTemplate implements CcdPageConfiguration {

    private final Map<String, String> showConditions;

    public IssueFinalDecisionSelectTemplate(Map<String, String> showConditions) {
        this.showConditions = showConditions;
    }

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueFinalDecisionSelectTemplate", this::midEvent)
            .pageLabel("Select a template")
            .pageShowConditions(showConditions)
            .complex(CaseData::getCaseIssueFinalDecision)
            .mandatoryWithLabel(CaseIssueFinalDecision::getDecisionTemplate, "Final Decision Templates")
            .done();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> midEvent(CaseDetails<CaseData, State> details,
                                                                  CaseDetails<CaseData, State> detailsBefore) {

        final CaseData caseData = details.getData();
        final DecisionTemplate decision = caseData.getCaseIssueFinalDecision().getDecisionTemplate();
        caseData.setDecisionMainContent(EventUtil.getMainContent(decision));

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .build();
    }

}
