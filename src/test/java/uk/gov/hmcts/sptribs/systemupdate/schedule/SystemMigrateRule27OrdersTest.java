package uk.gov.hmcts.sptribs.systemupdate.schedule;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.sptribs.caseworker.model.DraftOrderCIC;
import uk.gov.hmcts.sptribs.caseworker.model.DraftOrderContentCIC;
import uk.gov.hmcts.sptribs.caseworker.model.Order;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.OrderTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.systemupdate.event.SystemMigrateRule27Orders;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.systemupdate.event.SystemMigrateRule27Orders.SYSTEM_MIGRATE_RULE_27_ORDERS;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.createCaseDataConfigBuilder;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.getEventsFrom;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.cicCase;

@ExtendWith(MockitoExtension.class)
public class SystemMigrateRule27OrdersTest {

    @InjectMocks
    SystemMigrateRule27Orders systemMigrateRule27Orders;

    @Test
    void shouldAddConfigurationToConfigBuilder() {
        //Given
        final ConfigBuilderImpl<CaseData, State, UserRole> configBuilder = createCaseDataConfigBuilder();

        //When
        systemMigrateRule27Orders.configure(configBuilder);

        //Then
        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::getId)
            .contains(SYSTEM_MIGRATE_RULE_27_ORDERS);
    }

    @Test
    void shouldSetDraftOrderContentCICOrderTemplateToGeneralDirectionsWhenRule27OrderTemplateExists() {
        //Given
        CaseData caseData = caseData();
        addDraftOrderContentCICOrderTemplate(caseData);

        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        caseDetails.setData(caseData);

        //When
        AboutToStartOrSubmitResponse<CaseData, State> response =
                systemMigrateRule27Orders.aboutToSubmit(caseDetails, null);

        //Then
        assertThat(response.getData().getDraftOrderContentCIC().getOrderTemplate())
            .isEqualTo(OrderTemplate.CIC6_GENERAL_DIRECTIONS);
        assertThat(response.getData().getCicCase().getDraftOrderCICList()).isNull();
        assertThat(response.getData().getCicCase().getOrderList()).isNull();
        assertThat(response.getData().getCicCase().getRemovedDraftList()).isNull();
    }

    @Test
    void shouldSetCicCaseDraftOrderCICListOrderTemplateToGeneralDirectionsWhenRule27OrderTemplateExists() {
        //Given
        CaseData caseData = caseData();
        CicCase cicCase = cicCase();
        caseData.setCicCase(cicCase);
        addCicCaseDraftOrderCICList(caseData);

        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        caseDetails.setData(caseData);

        //When
        AboutToStartOrSubmitResponse<CaseData, State> response =
            systemMigrateRule27Orders.aboutToSubmit(caseDetails, null);

        //Then
        assertThat(response.getData().getCicCase().getDraftOrderCICList().getFirst().getValue()
            .getDraftOrderContentCIC().getOrderTemplate()).isEqualTo(OrderTemplate.CIC6_GENERAL_DIRECTIONS);
        assertThat(response.getData().getDraftOrderContentCIC().getOrderTemplate()).isNull();
        assertThat(response.getData().getCicCase().getOrderList()).isNull();
        assertThat(response.getData().getCicCase().getRemovedDraftList()).isNull();
    }

    @Test
    void shouldSetCicCaseOrderListOrderTemplateToGeneralDirectionsWhenRule27OrderTemplateExists() {
        //Given
        CaseData caseData = caseData();
        CicCase cicCase = cicCase();
        caseData.setCicCase(cicCase);
        addCicCaseOrderList(caseData);

        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        caseDetails.setData(caseData);

        //When
        AboutToStartOrSubmitResponse<CaseData, State> response =
                systemMigrateRule27Orders.aboutToSubmit(caseDetails, null);

        //Then
        assertThat(response.getData().getCicCase().getOrderList().getFirst().getValue().getDraftOrder()
            .getDraftOrderContentCIC().getOrderTemplate()).isEqualTo(OrderTemplate.CIC6_GENERAL_DIRECTIONS);
        assertThat(response.getData().getDraftOrderContentCIC().getOrderTemplate()).isNull();
        assertThat(response.getData().getCicCase().getDraftOrderCICList()).isNull();
        assertThat(response.getData().getCicCase().getRemovedDraftList()).isNull();
    }

    @Test
    void shouldSetCicCaseRemovedDraftListOrderTemplateToGeneralDirectionsWhenRule27OrderTemplateExists() {
        //Given
        CaseData caseData = caseData();
        CicCase cicCase = cicCase();
        caseData.setCicCase(cicCase);
        addCicCaseRemovedDraftList(caseData);

        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        caseDetails.setData(caseData);

        //When
        AboutToStartOrSubmitResponse<CaseData, State> response =
            systemMigrateRule27Orders.aboutToSubmit(caseDetails, null);

        //Then
        assertThat(response.getData().getCicCase().getRemovedDraftList().getFirst().getValue().getDraftOrderContentCIC()
            .getOrderTemplate()).isEqualTo(OrderTemplate.CIC6_GENERAL_DIRECTIONS);
        assertThat(response.getData().getDraftOrderContentCIC().getOrderTemplate()).isNull();
        assertThat(response.getData().getCicCase().getDraftOrderCICList()).isNull();
        assertThat(response.getData().getCicCase().getOrderList()).isNull();
    }

    @ParameterizedTest
    @EnumSource(value = OrderTemplate.class, names = {"CIC3_RULE_27"}, mode = EnumSource.Mode.EXCLUDE)
    void shouldNotChangeOrderTemplatesToGeneralDirectionsWhenTemplatesAreNotRule27(
        OrderTemplate nonRule27OrderTemplate) {

        //Given
        CaseData caseData = caseData();
        addDraftOrderContentCICOrderTemplate(caseData);
        caseData.getDraftOrderContentCIC().setOrderTemplate(nonRule27OrderTemplate);
        addCicCaseDraftOrderCICList(caseData);
        caseData.getCicCase().getDraftOrderCICList().getFirst().getValue().getDraftOrderContentCIC()
            .setOrderTemplate(nonRule27OrderTemplate);
        addCicCaseOrderList(caseData);
        caseData.getCicCase().getOrderList().getFirst().getValue().getDraftOrder().getDraftOrderContentCIC()
            .setOrderTemplate(nonRule27OrderTemplate);
        addCicCaseRemovedDraftList(caseData);
        caseData.getCicCase().getRemovedDraftList().getFirst().getValue().getDraftOrderContentCIC()
            .setOrderTemplate(nonRule27OrderTemplate);

        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        caseDetails.setData(caseData);

        //When
        AboutToStartOrSubmitResponse<CaseData, State> response =
                systemMigrateRule27Orders.aboutToSubmit(caseDetails, null);

        //Then
        assertThat(response.getData().getDraftOrderContentCIC().getOrderTemplate())
            .isEqualTo(nonRule27OrderTemplate);
        assertThat(response.getData().getCicCase().getDraftOrderCICList().getFirst().getValue()
            .getDraftOrderContentCIC().getOrderTemplate()).isEqualTo(nonRule27OrderTemplate);
        assertThat(response.getData().getCicCase().getOrderList().getFirst().getValue()
            .getDraftOrder().getDraftOrderContentCIC().getOrderTemplate()).isEqualTo(nonRule27OrderTemplate);
        assertThat(response.getData().getCicCase().getRemovedDraftList().getFirst().getValue()
            .getDraftOrderContentCIC().getOrderTemplate()).isEqualTo(nonRule27OrderTemplate);
    }

    @Test
    void shouldNotChangeNullAndEmptyValues() {
        //Given
        CaseData caseData = caseData();
        caseData.setDraftOrderContentCIC(null);
        CicCase cicCase = cicCase();
        caseData.setCicCase(cicCase);
        addCicCaseDraftOrderCICList(caseData);
        caseData.getCicCase().setDraftOrderCICList(new ArrayList<>());
        addCicCaseOrderList(caseData);
        caseData.getCicCase().setOrderList(new ArrayList<>());
        addCicCaseRemovedDraftList(caseData);
        caseData.getCicCase().setRemovedDraftList(new ArrayList<>());

        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        caseDetails.setData(caseData);

        //When
        AboutToStartOrSubmitResponse<CaseData, State> response =
                systemMigrateRule27Orders.aboutToSubmit(caseDetails, null);

        //Then
        assertThat(response.getData().getDraftOrderContentCIC()).isNull();
        assertThat(response.getData().getCicCase().getDraftOrderCICList()).isEmpty();
        assertThat(response.getData().getCicCase().getOrderList()).isEmpty();
        assertThat(response.getData().getCicCase().getRemovedDraftList()).isEmpty();
    }

    private void addDraftOrderContentCICOrderTemplate(CaseData caseData) {
        caseData.getDraftOrderContentCIC().setOrderTemplate(OrderTemplate.CIC3_RULE_27);
    }

    private void addCicCaseDraftOrderCICList(CaseData caseData) {
        caseData.getCicCase().setDraftOrderCICList(createDraftOrderContentCICListWithRule27OrderTemplate());
    }

    private void addCicCaseOrderList(CaseData caseData) {
        caseData.getCicCase().setOrderList(createOrderListWithRule27OrderTemplate());
    }

    private void addCicCaseRemovedDraftList(CaseData caseData) {
        caseData.getCicCase().setRemovedDraftList(createDraftOrderContentCICListWithRule27OrderTemplate());
    }

    private List<ListValue<DraftOrderCIC>> createDraftOrderContentCICListWithRule27OrderTemplate() {
        DraftOrderCIC draftOrderCIC = new DraftOrderCIC();
        draftOrderCIC.setDraftOrderContentCIC(createDraftOrderContentCICWithRule27OrderTemplate());
        ListValue<DraftOrderCIC> listValue = new ListValue<>();
        listValue.setId("1");
        listValue.setValue(draftOrderCIC);
        return List.of(listValue);
    }

    private List<ListValue<Order>> createOrderListWithRule27OrderTemplate() {
        Order order = new Order();
        DraftOrderCIC draftOrderCIC = new DraftOrderCIC();
        draftOrderCIC.setDraftOrderContentCIC(createDraftOrderContentCICWithRule27OrderTemplate());
        order.setDraftOrder(draftOrderCIC);
        ListValue<Order> listValue = new ListValue<>();
        listValue.setId("1");
        listValue.setValue(order);
        return List.of(listValue);
    }

    private DraftOrderContentCIC createDraftOrderContentCICWithRule27OrderTemplate() {
        DraftOrderContentCIC draftOrderContentCIC = new DraftOrderContentCIC();
        draftOrderContentCIC.setOrderTemplate(OrderTemplate.CIC3_RULE_27);
        return draftOrderContentCIC;
    }
}
