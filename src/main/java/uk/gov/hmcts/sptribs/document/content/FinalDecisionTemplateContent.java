package uk.gov.hmcts.sptribs.document.content;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;

import java.util.Map;

@Component
public class FinalDecisionTemplateContent {

    public Map<String, Object> apply(final CaseData caseData,
                                     final Long ccdCaseReference) {

        return DecisionTemplateContent.apply(caseData, ccdCaseReference);
    }

}
