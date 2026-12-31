package uk.gov.hmcts.sptribs.caseworker.helper;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.sptribs.ciccase.model.OrderTemplate;

import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

class OrderTemplateHelperTest {

    @Test
    void shouldRemoveRetiredOrderTemplates() {
        EnumSet<OrderTemplate> orderTemplates = EnumSet.allOf(OrderTemplate.class);
        OrderTemplateHelper.removeRetiredOrderTemplates(orderTemplates);
        assertThat(orderTemplates).doesNotContain(OrderTemplate.CIC3_RULE_27);
    }

}
