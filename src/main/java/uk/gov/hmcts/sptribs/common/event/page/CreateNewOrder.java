package uk.gov.hmcts.sptribs.common.event.page;

import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.FieldCollection;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.caseworker.model.DraftOrderContentCIC;
import uk.gov.hmcts.sptribs.caseworker.util.DynamicListUtil;
import uk.gov.hmcts.sptribs.caseworker.util.EventUtil;
import uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.OrderTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

import static org.apache.commons.lang3.StringUtils.isEmpty;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_CREATE_AND_SEND_ORDER;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_CREATE_DRAFT_ORDER;

public class CreateNewOrder implements CcdPageConfiguration {

    public static final String HIDDEN = "LabelCreateNewOrder=\"HIDDEN\"";
    private static final String NEVER_SHOW = "orderContentOrderTemplate=\"NEVER_SHOW\"";

    private final String pageId;
    private final String eventId;

    public CreateNewOrder(String pageId, String eventId) {
        this.pageId = pageId;
        this.eventId = eventId;
    }

    @Override
    public void addTo(PageBuilder pageBuilder) {
        String label = "LabelCreateNewOrder";
        if (eventId.equals(CASEWORKER_CREATE_DRAFT_ORDER)) {
            label = "LabelCreateDraftOrder";
        }
        FieldCollection
            .FieldCollectionBuilder<CaseData, State, Event.EventBuilder<CaseData, UserRole, State>>
            fieldCollectionBuilder =
                pageBuilder
                .page(pageId, this::midEvent)
                .pageLabel("Create order")
                .label(label, "")
                .label("createDraftOrder", "Draft to be created")
                .complex(CaseData::getDraftOrderContentCIC)
                    .readonly(DraftOrderContentCIC::getOrderTemplate, HIDDEN, true)
                    .done()
                .complex(CaseData::getCicCase)
                    .readonly(CicCase::getTemplateDynamicList)
                    .done();

        if (eventId.equals(CASEWORKER_CREATE_AND_SEND_ORDER)) {
            fieldCollectionBuilder.pageShowConditions(PageShowConditionsUtil.createAndSendOrderConditions())
                .complex(CaseData::getCicCase)
                    .readonly(CicCase::getReferralTypeForWA, HIDDEN, true)
                    .done()
                .done();
        } else if (eventId.equals(CASEWORKER_CREATE_DRAFT_ORDER)) {
            fieldCollectionBuilder
                .complex(CaseData::getCicCase)
                    .readonly(CicCase::getReferralTypeForWA, NEVER_SHOW)
                    .done()
                .done();
        }
    }

    public AboutToStartOrSubmitResponse<CaseData, State> midEvent(CaseDetails<CaseData, State> details,
                                                                  CaseDetails<CaseData, State> detailsBefore) {

        final CaseData caseData = details.getData();
        final CicCase cicCase = caseData.getCicCase();

        if (cicCase.getTemplateDynamicList() != null) {
            OrderTemplate selectedValue = DynamicListUtil.getEnumFromUuid(
                cicCase.getTemplateDynamicList().getValueCode(),
                OrderTemplate.class);
            DraftOrderContentCIC draftOrderContentCIC = DraftOrderContentCIC.builder()
                .orderTemplate(selectedValue)
                .mainContent(EventUtil.getOrderMainContent(selectedValue))
                .build();
            caseData.setDraftOrderContentCIC(draftOrderContentCIC);
        }

        if (isEmpty(caseData.getCicCase().getReferralTypeForWA())) {
            caseData.getCicCase().setReferralTypeForWA("");
        }

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
                .data(caseData)
                .build();
    }

}
