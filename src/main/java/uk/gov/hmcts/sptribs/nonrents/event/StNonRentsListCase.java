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
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingResponses;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;

/**
 * {@code list-case} — books the hearing while the case is being prepared. The state does not
 * change: the hearing notice is a separate step, and it is what moves the case on.
 */
@Component
public class StNonRentsListCase implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("list-case")
            .forStates(AwaitingResponses, CasePreparation)
            .name("List case")
            .description("Record the hearing date, venue and panel")
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("listCasePage")
                .pageLabel("Listing")
                .complex(StNonRentsCaseData::getHearing)
                    .mandatory(StNonRentsHearing::getHearingDate)
                    .mandatory(StNonRentsHearing::getVenue)
                    .optional(StNonRentsHearing::getPanel)
                    .mandatory(StNonRentsHearing::getRoomBooked)
                    .done()
            .done();
    }
}
