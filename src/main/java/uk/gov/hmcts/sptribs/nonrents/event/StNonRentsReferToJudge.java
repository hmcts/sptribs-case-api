package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsReferral;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.LEGAL_OFFICER;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;

/**
 * {@code refer-to-judge} — from any open state to AwaitingDirections, recording where the case
 * was so the judge can see what it was waiting on.
 */
@Component
public class StNonRentsReferToJudge implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    static final EnumSet<StNonRentsState> REFERABLE = EnumSet.complementOf(EnumSet.of(AwaitingDirections, Closed));

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("refer-to-judge")
            .forStateTransition(REFERABLE, AwaitingDirections)
            .name("Refer to judge")
            .description("Refer the case to a judge for directions")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN, LEGAL_OFFICER))
            .grantHistoryOnly(observers(ADMIN, LEGAL_OFFICER))
            .fields()
            .page("referToJudgePage")
                .pageLabel("Refer to judge")
                .complex(StNonRentsCaseData::getReferral)
                    .mandatory(StNonRentsReferral::getReason)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        // CCD has already moved details to the post-state; the state being left is on beforeDetails.
        data.getReferral().setReferredFromState(beforeDetails.getState().getName());
        return moveTo(data, AwaitingDirections);
    }
}
