package uk.gov.hmcts.sptribs.systemupdate.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.sptribs.caseworker.model.DraftOrderCIC;
import uk.gov.hmcts.sptribs.caseworker.model.Order;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.OrderTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;

import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.SYSTEM_UPDATE;
import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE_DELETE;

@Component
@Slf4j
public class SystemMigrateRule27Orders implements CCDConfig<CaseData, State, UserRole> {

    public static final String SYSTEM_MIGRATE_RULE_27_ORDERS = "system-migrate-rule-27-orders";

    @Override
    public void configure(final ConfigBuilder<CaseData, State, UserRole> configBuilder) {
        configBuilder
            .event(SYSTEM_MIGRATE_RULE_27_ORDERS)
            .forAllStates()
            .aboutToSubmitCallback(this::aboutToSubmit)
            .name("Migrate rule 27 orders")
            .description("Migrate rule 27 orders to general directions for old cases")
            .grant(CREATE_READ_UPDATE_DELETE, SYSTEM_UPDATE);
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmit(final CaseDetails<CaseData, State> details,
                                                                   final CaseDetails<CaseData, State> beforeDetails) {

        log.info("Migrating rule 27 order template to general directions for case ID: {}", details.getId());
        CaseData data = details.getData();

        boolean draftOrderContentCICOrderTemplateExists = data.getDraftOrderContentCIC() != null;
        boolean cicCaseDraftOrderCICListExists = data.getCicCase().getDraftOrderCICList() != null
            && !data.getCicCase().getDraftOrderCICList().isEmpty();
        boolean cicCaseOrderListExists = data.getCicCase().getOrderList() != null
            && !data.getCicCase().getOrderList().isEmpty();
        boolean cicCaseRemovedDraftListExists = data.getCicCase().getRemovedDraftList() != null
            && !data.getCicCase().getRemovedDraftList().isEmpty();


        if (draftOrderContentCICOrderTemplateExists
                && data.getDraftOrderContentCIC().getOrderTemplate() == OrderTemplate.CIC3_RULE_27) {
            data.getDraftOrderContentCIC().setOrderTemplate(OrderTemplate.CIC6_GENERAL_DIRECTIONS);
        }

        if (cicCaseDraftOrderCICListExists) {
            for (ListValue<DraftOrderCIC> draftOrderListValue : data.getCicCase().getDraftOrderCICList()) {
                if (draftOrderListValue.getValue().getDraftOrderContentCIC().getOrderTemplate()
                        == OrderTemplate.CIC3_RULE_27) {
                    draftOrderListValue.getValue()
                        .getDraftOrderContentCIC().setOrderTemplate(OrderTemplate.CIC6_GENERAL_DIRECTIONS);
                }
            }
        }

        if (cicCaseOrderListExists) {
            for (ListValue<Order> orderListValue : data.getCicCase().getOrderList()) {
                if (orderListValue.getValue().getDraftOrder().getDraftOrderContentCIC().getOrderTemplate()
                        == OrderTemplate.CIC3_RULE_27) {
                    orderListValue.getValue()
                        .getDraftOrder().getDraftOrderContentCIC().setOrderTemplate(OrderTemplate.CIC6_GENERAL_DIRECTIONS);
                }
            }
        }

        if (cicCaseRemovedDraftListExists) {
            for (ListValue<DraftOrderCIC> removedDraftOrderListValue : data.getCicCase().getRemovedDraftList()) {
                if (removedDraftOrderListValue.getValue().getDraftOrderContentCIC().getOrderTemplate()
                        == OrderTemplate.CIC3_RULE_27) {
                    removedDraftOrderListValue.getValue()
                        .getDraftOrderContentCIC().setOrderTemplate(OrderTemplate.CIC6_GENERAL_DIRECTIONS);
                }
            }
        }

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
                .data(data)
                .build();
    }
}
