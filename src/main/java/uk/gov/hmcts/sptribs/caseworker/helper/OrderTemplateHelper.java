package uk.gov.hmcts.sptribs.caseworker.helper;

import uk.gov.hmcts.sptribs.ciccase.model.OrderTemplate;

import java.util.EnumSet;

public final class OrderTemplateHelper {

    private OrderTemplateHelper() {
    }

    private static final EnumSet<OrderTemplate> RETIRED_ORDER_TEMPLATES = EnumSet.of(OrderTemplate.CIC3_RULE_27);

    public static void removeRetiredOrderTemplates(EnumSet<OrderTemplate> orderTemplates) {
        orderTemplates.removeAll(RETIRED_ORDER_TEMPLATES);
    }
}