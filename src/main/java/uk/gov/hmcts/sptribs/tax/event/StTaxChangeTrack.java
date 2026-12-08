package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxCategorisation;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

import java.time.LocalDate;
import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.REGISTRAR;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.TRACK_CHANGEABLE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.socDueDate;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingStatementOfCase;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.WithRegistrar;

/**
 * {@code change-track} — re-routes the case when it was put on the wrong track.
 *
 * <p>The new track decides where the case goes. Basic has no statement of case, so it goes to
 * listing. Any other track waits for the statement of case, with the due date worked out again
 * for that track, unless one has already been recorded: then a default paper case is ready for
 * decision and a standard or complex one goes to the registrar.
 */
@Component
public class StTaxChangeTrack implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("change-track")
            .forStateTransition(TRACK_CHANGEABLE,
                EnumSet.of(AwaitingStatementOfCase, ReadyToList, AwaitingDecision, WithRegistrar))
            .name("Change track")
            .description("Move the case to a different track")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN, REGISTRAR))
            .grantHistoryOnly(observers(ADMIN, REGISTRAR))
            .fields()
            .page("changeTrackPage")
                .pageLabel("Change track")
                .complex(StTaxCaseData::getCategorisation)
                    .mandatory(StTaxCategorisation::getTrack)
                    .mandatory(StTaxCategorisation::getTrackChangeReason)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        final StTaxCategorisation categorisation = data.getCategorisation();
        final StTaxTrack track = categorisation.getTrack();
        if (track == null) {
            return reject(data, "Choose the new track");
        }
        final StTaxTrack previous = previousTrack(beforeDetails);
        if (track == previous) {
            return reject(data, "The case is already on the " + track.getLabel() + " track. Choose a different track");
        }

        if (track == StTaxTrack.BASIC) {
            categorisation.setSocDueDate(null);
            return moveTo(data, ReadyToList);
        }
        categorisation.setHmrcBundleDueDate(null);
        if (data.getStatementOfCase().getReceivedDate() == null) {
            final LocalDate acknowledged = categorisation.getAcknowledgementDate() != null
                ? categorisation.getAcknowledgementDate() : LocalDate.now();
            categorisation.setSocDueDate(socDueDate(track, acknowledged));
            return moveTo(data, AwaitingStatementOfCase);
        }
        return moveTo(data, track == StTaxTrack.DEFAULT_PAPER ? AwaitingDecision : WithRegistrar);
    }

    private static StTaxTrack previousTrack(final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {
        return beforeDetails == null || beforeDetails.getData() == null
            ? null : beforeDetails.getData().getCategorisation().getTrack();
    }
}
