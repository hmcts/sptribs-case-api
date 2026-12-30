package uk.gov.hmcts.sptribs.caseworker.event.page;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.caseworker.util.DynamicListUtil;
import uk.gov.hmcts.sptribs.caseworker.util.EventUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

import static uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil.issueFinalDecisionShowConditions;


@Slf4j
@Component
public class IssueFinalDecisionSelectTemplate implements CcdPageConfiguration {

    public static final String HIDDEN = "LabelCreateFinalDecision=\"HIDDEN\"";

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueFinalDecisionSelectTemplate", this::midEvent)
            .pageLabel("Select a template")
            .label("LabelCreateFinalDecision", "")
            .pageShowConditions(issueFinalDecisionShowConditions())
            .complex(CaseData::getCaseIssueFinalDecision)
                .readonly(CaseIssueFinalDecision::getDecisionTemplate, HIDDEN, true)
                .done()
            .complex(CaseData::getCicCase)
                .mandatoryWithLabel(CicCase::getTemplateDynamicList, "Final Decision Templates")
                .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> midEvent(CaseDetails<CaseData, State> details,
                                                                  CaseDetails<CaseData, State> detailsBefore) {

        final CaseData caseData = details.getData();

        if (caseData.getCicCase().getTemplateDynamicList() != null) {
            DecisionTemplate selectedValue = DynamicListUtil.getEnumFromUuid(
                caseData.getCicCase().getTemplateDynamicList().getValueCode(),
                DecisionTemplate.class);
            caseData.getCaseIssueFinalDecision().setDecisionTemplate(selectedValue);
            caseData.setDecisionMainContent(EventUtil.getMainContent(selectedValue));
        }

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .build();
    }

}
