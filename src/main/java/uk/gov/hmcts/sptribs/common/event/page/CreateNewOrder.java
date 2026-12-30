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

public class CreateNewOrder implements CcdPageConfiguration {

    public static final String HIDDEN = "LabelCreateNewOrder=\"HIDDEN\"";


    private final String pageId;
    private final String eventId;

    public CreateNewOrder(String pageId, String eventId) {
        this.pageId = pageId;
        this.eventId = eventId;
    }

    @Override
    public void addTo(PageBuilder pageBuilder) {
        FieldCollection
            .FieldCollectionBuilder<CaseData, State, Event.EventBuilder<CaseData, UserRole, State>>
            fieldCollectionBuilder =
                pageBuilder
                .page(pageId, this::midEvent)
                .pageLabel("Create order")
                .label("LabelCreateNewOrder", "")
                .label("createDraftOrder", "Draft to be created")
                // Readonly fields do not need retainHiddenValue - their data is not dropped even when hidden.
                // However, in CCD/XUI, if a page is hidden by PageShowCondition, the display context (e.g. readonly) is not read.
                // Therefore, we need to add retainHiddenValue anyway.
                .complex(CaseData::getDraftOrderContentCIC)
                    .readonly(DraftOrderContentCIC::getOrderTemplate, HIDDEN, true)
                    .done()
                .complex(CaseData::getCicCase)
                    .mandatory(CicCase::getTemplateDynamicList)
                    .readonly(CicCase::getReferralTypeForWA, HIDDEN, true)
                    .done();

        if (eventId.equals(CASEWORKER_CREATE_AND_SEND_ORDER)) {
            fieldCollectionBuilder.pageShowConditions(PageShowConditionsUtil.createAndSendOrderConditions())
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
