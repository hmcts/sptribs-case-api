package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplicationType;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDefaultRoute;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDeterminationRoute;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDirections;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingPreference;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;
import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.JUDGE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.unchanged;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingResponses;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;

/**
 * {@code give-directions} — AwaitingDirections to AwaitingResponses, or CasePreparation.
 *
 * <p>The judge decides how the application will be determined. A paper determination needs
 * nothing more from the parties and goes straight to case preparation; a hearing waits for
 * the parties' responses to the directions first.
 */
@Component
public class StNonRentsGiveDirections implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    static final int RESPONSE_DAYS = 28;

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("give-directions")
            .forStateTransition(AwaitingDirections, EnumSet.of(AwaitingResponses, CasePreparation))
            .name("Give directions")
            .description("Direct how the application will be determined")
            .aboutToStartCallback(this::aboutToStart)
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(JUDGE))
            .grantHistoryOnly(observers(JUDGE))
            .fields()
            .page("giveDirectionsPage")
                .pageLabel("Directions")
                .complex(StNonRentsCaseData::getHearingPreference)
                    .readonly(StNonRentsHearingPreference::getPaperDeterminationRequested)
                    .done()
                .complex(StNonRentsCaseData::getDirections)
                    .mandatory(StNonRentsDirections::getDeterminationRoute)
                    .optional(StNonRentsDirections::getCaseManagementHearingHeld)
                    .optional(StNonRentsDirections::getCmhNotes, "dirCaseManagementHearingHeld=\"Yes\"")
                    .mandatory(StNonRentsDirections::getMediationSuitable)
                    .optional(StNonRentsDirections::getProvisionalHearingDate)
                    .optional(StNonRentsDirections::getListingWindow)
                    .mandatory(StNonRentsDirections::getResponsesDueDate)
                    .mandatory(StNonRentsDirections::getDirectionsText)
                    .done()
            .done();
    }

    /** Pre-fills the usual answers: the application type's normal route, and 28 days to respond. */
    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToStart(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details) {

        final StNonRentsCaseData data = details.getData();
        final StNonRentsDirections directions = data.getDirections();
        if (directions.getResponsesDueDate() == null) {
            directions.setResponsesDueDate(LocalDate.now().plusDays(RESPONSE_DAYS));
        }
        final StNonRentsApplicationType type = data.getApplication().getApplicationType();
        if (directions.getDeterminationRoute() == null && type != null) {
            directions.setDeterminationRoute(type.getDefaultRoute() == StNonRentsDefaultRoute.PAPER
                ? StNonRentsDeterminationRoute.PAPER
                : StNonRentsDeterminationRoute.ORAL_HEARING);
        }
        return unchanged(data);
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        return data.getDirections().getDeterminationRoute() == StNonRentsDeterminationRoute.PAPER
            ? moveTo(data, CasePreparation)
            : moveTo(data, AwaitingResponses);
    }
}
