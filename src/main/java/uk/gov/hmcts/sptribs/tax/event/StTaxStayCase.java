package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxStay;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.REGISTRAR;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.STAYABLE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Stayed;

/**
 * {@code stay-case} — from the working states to Stayed (a GLiMR clock stop).
 *
 * <p>The state the case was in is stored, so {@code lift-stay} can put it back.
 */
@Component
public class StTaxStayCase implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("stay-case")
            .forStateTransition(STAYABLE, Stayed)
            .name("Stay case")
            .description("Stop the clock on the case until a review date")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN, REGISTRAR))
            .grantHistoryOnly(observers(ADMIN, REGISTRAR))
            .fields()
            .page("stayCasePage")
                .pageLabel("Stay case")
                .complex(StTaxCaseData::getStay)
                    .mandatory(StTaxStay::getReason)
                    .mandatory(StTaxStay::getLeadCaseReference, "stayReason=\"LEAD_CASE_RULE_18\"")
                    .mandatory(StTaxStay::getReviewDate)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        // CCD has already moved details to the post-state; the state being left is on beforeDetails.
        data.getStay().setPreviousState(beforeDetails.getState().getName());
        return moveTo(data, Stayed);
    }
}
