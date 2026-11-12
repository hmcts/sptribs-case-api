package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsJurisdictionDecision;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsVetting;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.LEGAL_OFFICER;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.close;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.OUT_OF_JURISDICTION;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Vetting;

/**
 * {@code jurisdiction-decision} — Vetting to AwaitingDirections, or Closed.
 *
 * <p>The legal officer's call, and only once the application is complete: a valid application
 * goes to a judge for directions, one outside the tribunal's jurisdiction is closed.
 */
@Component
public class StNonRentsDecideJurisdiction implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("jurisdiction-decision")
            .forStateTransition(Vetting, EnumSet.of(AwaitingDirections, Closed))
            .name("Decide jurisdiction")
            .description("Decide whether the tribunal has jurisdiction")
            .showCondition("vetCompletenessOutcome=\"COMPLETE\"")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(LEGAL_OFFICER))
            .grantHistoryOnly(observers(LEGAL_OFFICER))
            .fields()
            .page("jurisdictionDecisionPage")
                .pageLabel("Jurisdiction")
                .complex(StNonRentsCaseData::getVetting)
                    .mandatory(StNonRentsVetting::getJurisdictionDecision)
                    .mandatory(StNonRentsVetting::getJurisdictionReason, "vetJurisdictionDecision=\"NOT_VALID\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        final StNonRentsVetting vetting = data.getVetting();
        if (vetting.getJurisdictionDecision() == StNonRentsJurisdictionDecision.NOT_VALID) {
            return close(data, OUT_OF_JURISDICTION, vetting.getJurisdictionReason());
        }
        return moveTo(data, AwaitingDirections);
    }
}
