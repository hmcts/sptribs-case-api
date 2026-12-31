package uk.gov.hmcts.sptribs.caseworker.helper;

import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;

import java.util.EnumSet;

public final class DecisionTemplateHelper {

    private DecisionTemplateHelper() {
    }

    private static final EnumSet<DecisionTemplate> RETIRED_DECISION_TEMPLATES =
        EnumSet.of(DecisionTemplate.STRIKE_OUT_DECISION_NOTICE);

    public static void removeRetiredDecisionTemplates(EnumSet<DecisionTemplate> decisionTemplates) {
        decisionTemplates.removeAll(RETIRED_DECISION_TEMPLATES);
    }
}
