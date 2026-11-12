package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsPermissionToAppeal;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Decided;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.PermissionToAppeal;

/**
 * {@code request-pta} — Decided to PermissionToAppeal, recording a party's request for
 * permission to appeal to the Upper Tribunal.
 */
@Component
public class StNonRentsRequestPta implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("request-pta")
            .forStateTransition(Decided, PermissionToAppeal)
            .name("Request permission to appeal")
            .description("Referred to the judge who heard the case")
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("requestPtaPage")
                .pageLabel("Permission to appeal")
                .complex(StNonRentsCaseData::getPermissionToAppeal)
                    .mandatory(StNonRentsPermissionToAppeal::getRequestedDate)
                    .mandatory(StNonRentsPermissionToAppeal::getRequestedBy)
                    .done()
            .done();
    }
}
