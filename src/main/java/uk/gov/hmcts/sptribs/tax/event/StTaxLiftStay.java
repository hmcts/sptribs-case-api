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

import java.util.Optional;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.REGISTRAR;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.STAYABLE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Stayed;

/**
 * {@code lift-stay} — Stayed back to the state the case was in when it was stayed.
 */
@Component
public class StTaxLiftStay implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("lift-stay")
            .forStateTransition(Stayed, STAYABLE)
            .name("Lift stay")
            .description("Restart the clock and return the case to where it was")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN, REGISTRAR))
            .grantHistoryOnly(observers(ADMIN, REGISTRAR))
            .fields()
            .page("liftStayPage")
                .pageLabel("Lift stay")
                .complex(StTaxCaseData::getStay)
                    .readonly(StTaxStay::getReason)
                    .readonly(StTaxStay::getLeadCaseReference, "stayReason=\"LEAD_CASE_RULE_18\"")
                    .readonly(StTaxStay::getReviewDate)
                    .optional(StTaxStay::getLiftNotes)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        final Optional<StTaxState> previous = StTaxState.fromName(data.getStay().getPreviousState());
        if (previous.isEmpty() || !STAYABLE.contains(previous.get())) {
            return reject(data, "The state the case was in before the stay is not known");
        }
        data.getStay().setPreviousState(null);
        return moveTo(data, previous.get());
    }
}
