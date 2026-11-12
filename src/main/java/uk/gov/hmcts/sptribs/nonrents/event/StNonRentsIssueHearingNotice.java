package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDeterminationRoute;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDirections;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsFees;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearing;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeStatus;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;
import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingHearingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.ReadyForHearing;

/**
 * {@code issue-hearing-notice} — CasePreparation to AwaitingHearingFee, ReadyForHearing or
 * AwaitingDirections.
 *
 * <p>Nothing is asked: where the case goes follows from what is already on it. With no date
 * to give notice of, a judge has to direct one. An oral hearing on an application type that
 * carries a hearing fee waits for the fee; everything else is ready to be heard.
 */
@Component
public class StNonRentsIssueHearingNotice implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    private static final EnumSet<StNonRentsDeterminationRoute> HEARD_ORALLY = EnumSet.of(
        StNonRentsDeterminationRoute.ORAL_HEARING, StNonRentsDeterminationRoute.INSPECTION_AND_HEARING);

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("issue-hearing-notice")
            .forStateTransition(CasePreparation, EnumSet.of(AwaitingHearingFee, ReadyForHearing, AwaitingDirections))
            .name("Issue hearing notice")
            .description("Notify the parties of the hearing, requesting the hearing fee where one is payable")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("issueHearingNoticePage")
                .pageLabel("Hearing notice")
                .complex(StNonRentsCaseData::getDirections)
                    .readonly(StNonRentsDirections::getDeterminationRoute)
                    .readonly(StNonRentsDirections::getProvisionalHearingDate)
                    .done()
                .complex(StNonRentsCaseData::getHearing)
                    .readonly(StNonRentsHearing::getHearingDate)
                    .readonly(StNonRentsHearing::getVenue)
                    .done()
                .complex(StNonRentsCaseData::getFees)
                    .readonly(StNonRentsFees::getHearingFeeAmount)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        if (data.getDirections().getProvisionalHearingDate() == null && data.getHearing().getHearingDate() == null) {
            data.getReferral().setReason("Directions required: there is no hearing date to give notice of");
            data.getReferral().setReferredFromState(CasePreparation.getName());
            return moveTo(data, AwaitingDirections);
        }

        final StNonRentsFees fees = data.getFees();
        if (HEARD_ORALLY.contains(data.getDirections().getDeterminationRoute()) && hasHearingFee(fees)) {
            fees.setHearingFeeStatus(StNonRentsHearingFeeStatus.DUE);
            fees.setHearingFeeRequestedDate(LocalDate.now());
            return moveTo(data, AwaitingHearingFee);
        }
        fees.setHearingFeeStatus(StNonRentsHearingFeeStatus.NOT_APPLICABLE);
        return moveTo(data, ReadyForHearing);
    }

    private static boolean hasHearingFee(final StNonRentsFees fees) {
        return fees.getHearingFeeAmount() != null && Long.parseLong(fees.getHearingFeeAmount()) > 0;
    }
}
