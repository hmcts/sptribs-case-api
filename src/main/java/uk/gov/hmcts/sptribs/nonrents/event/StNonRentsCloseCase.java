package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsClosure;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;
import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.JUDGE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.LEGAL_OFFICER;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;

/**
 * {@code close-case} — from any open state to Closed, for the closures the progression does not
 * reach by itself: a withdrawal, a strike-out, or a judge's direction.
 */
@Component
public class StNonRentsCloseCase implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("close-case")
            .forStateTransition(EnumSet.complementOf(EnumSet.of(Closed)), Closed)
            .name("Close case")
            .description("Close the case")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN, LEGAL_OFFICER, JUDGE))
            .fields()
            .page("closeCasePage")
                .pageLabel("Close case")
                .complex(StNonRentsCaseData::getClosure)
                    .mandatory(StNonRentsClosure::getReason)
                    .optional(StNonRentsClosure::getDetails)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        data.getClosure().setClosedDate(LocalDate.now());
        return moveTo(data, Closed);
    }
}
