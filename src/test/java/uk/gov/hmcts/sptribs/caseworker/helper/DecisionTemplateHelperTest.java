package uk.gov.hmcts.sptribs.caseworker.helper;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;

import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

public class DecisionTemplateHelperTest {

    @Test
    void shouldRemoveRetiredDecisionTemplates() {
        EnumSet<DecisionTemplate> decisionTemplates = EnumSet.allOf(DecisionTemplate.class);
        DecisionTemplateHelper.removeRetiredDecisionTemplates(decisionTemplates);
        assertThat(decisionTemplates).doesNotContain(DecisionTemplate.STRIKE_OUT_DECISION_NOTICE);
    }
}
