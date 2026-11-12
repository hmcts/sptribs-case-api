package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDirections;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsMediationOutcome;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.close;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.SETTLED_BY_MEDIATION;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingResponses;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;

/**
 * {@code record-mediation} — available only where the judge found the case suitable for
 * mediation. A settlement closes the case; otherwise it carries on where it was.
 */
@Component
public class StNonRentsRecordMediation implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("record-mediation")
            .forStateTransition(EnumSet.of(AwaitingResponses, CasePreparation),
                EnumSet.of(AwaitingResponses, CasePreparation, Closed))
            .name("Record mediation outcome")
            .description("Record whether mediation settled the case")
            .showCondition("dirMediationSuitable=\"Yes\"")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("recordMediationPage")
                .pageLabel("Mediation")
                .complex(StNonRentsCaseData::getDirections)
                    .mandatory(StNonRentsDirections::getMediationOutcome)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        if (data.getDirections().getMediationOutcome() == StNonRentsMediationOutcome.SETTLED) {
            return close(data, SETTLED_BY_MEDIATION, null);
        }
        return moveTo(data, details.getState());
    }
}
