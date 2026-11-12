package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCompletenessOutcome;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsVetting;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.reject;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingInformation;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Vetting;

/**
 * {@code completeness-check} — Vetting stays in Vetting, or goes to AwaitingInformation.
 *
 * <p>A complete application waits in vetting for the legal officer's jurisdiction decision;
 * an incomplete one goes back to the applicant with a due date.
 */
@Component
public class StNonRentsCompletenessCheck implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    private static final String MISSING = "vetCompletenessOutcome=\"MISSING_INFORMATION\"";

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("completeness-check")
            .forStateTransition(Vetting, EnumSet.of(Vetting, AwaitingInformation))
            .name("Check completeness")
            .description("Check the application has everything needed to vet it")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("completenessCheckPage")
                .pageLabel("Completeness check")
                .complex(StNonRentsCaseData::getVetting)
                    .mandatory(StNonRentsVetting::getCompletenessOutcome)
                    .mandatory(StNonRentsVetting::getInformationRequested, MISSING)
                    .mandatory(StNonRentsVetting::getInformationDueDate, MISSING)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        final StNonRentsVetting vetting = data.getVetting();
        if (vetting.getCompletenessOutcome() != StNonRentsCompletenessOutcome.MISSING_INFORMATION) {
            return moveTo(data, Vetting);
        }
        if (vetting.getInformationRequested() == null || vetting.getInformationDueDate() == null) {
            return reject(data, "Say what information is missing and when it is due");
        }
        vetting.setInformationReceived(null);
        vetting.setNoInformationAction(null);
        return moveTo(data, AwaitingInformation);
    }
}
