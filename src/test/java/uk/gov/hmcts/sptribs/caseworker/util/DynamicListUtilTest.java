package uk.gov.hmcts.sptribs.caseworker.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.type.DynamicList;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;

import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
public class DynamicListUtilTest {

    @Test
    void shouldGetStatusForPrivateFalse() {

        //When
        DynamicList result = DynamicListUtil.createDynamicListWithOneElement("element");

        //Then
        assertThat(result).isNotNull();
    }

    @Test
    void shouldRemoveRetiredOrderTemplatesWhenEnumTypeIsOrderTemplate() {
        EnumSet<DecisionTemplate> decisionTemplates = EnumSet.allOf(DecisionTemplate.class);

        DynamicList result = DynamicListUtil.createDynamicListFromDecisionTemplateEnumSet(
            decisionTemplates,
            DecisionTemplate::getLabel,
            null);

        assertThat(result.getListItems().toString())
            .doesNotContain(DecisionTemplate.STRIKE_OUT_DECISION_NOTICE.getLabel());
    }

}
