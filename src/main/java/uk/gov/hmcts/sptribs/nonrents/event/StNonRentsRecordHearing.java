package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearing;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.ReadyForHearing;

/**
 * {@code record-hearing} — ReadyForHearing to AwaitingDecision, once the application has been
 * heard or determined on paper.
 */
@Component
public class StNonRentsRecordHearing implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("record-hearing")
            .forStateTransition(ReadyForHearing, AwaitingDecision)
            .name("Record hearing")
            .description("Record that the application has been heard")
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("recordHearingPage")
                .pageLabel("Hearing")
                .complex(StNonRentsCaseData::getHearing)
                    .mandatory(StNonRentsHearing::getHearingType)
                    .mandatory(StNonRentsHearing::getHeldDate)
                    .done()
            .done();
    }
}
