package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsFees;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeStatus;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;
import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.close;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.reject;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.DEEMED_WITHDRAWN_HEARING_FEE;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingHearingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.ReadyForHearing;

/**
 * {@code record-hearing-fee} — AwaitingHearingFee to ReadyForHearing, or Closed, or a reminder
 * that leaves it where it is.
 *
 * <p>An unpaid hearing fee deems the application withdrawn, but only once the applicant has
 * been reminded; until then the event refuses to close the case.
 */
@Component
public class StNonRentsRecordHearingFee implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("record-hearing-fee")
            .forStateTransition(AwaitingHearingFee, EnumSet.of(ReadyForHearing, AwaitingHearingFee, Closed))
            .name("Record hearing fee")
            .description("Record payment of the hearing fee, or send a reminder")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("recordHearingFeePage")
                .pageLabel("Hearing fee")
                .complex(StNonRentsCaseData::getFees)
                    .readonly(StNonRentsFees::getHearingFeeAmount)
                    .readonly(StNonRentsFees::getHearingFeeRequestedDate)
                    .readonly(StNonRentsFees::getHearingFeeReminderDate)
                    .mandatory(StNonRentsFees::getHearingFeeAction)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        final StNonRentsFees fees = data.getFees();
        return switch (fees.getHearingFeeAction()) {
            case PAID -> {
                fees.setHearingFeeStatus(StNonRentsHearingFeeStatus.PAID);
                yield moveTo(data, ReadyForHearing);
            }
            case SEND_REMINDER -> {
                fees.setHearingFeeReminderDate(LocalDate.now());
                yield moveTo(data, AwaitingHearingFee);
            }
            case NOT_PAID -> {
                if (fees.getHearingFeeReminderDate() == null) {
                    yield reject(data, "Send a hearing fee reminder before treating the application as withdrawn");
                }
                fees.setHearingFeeStatus(StNonRentsHearingFeeStatus.NOT_PAID);
                yield close(data, DEEMED_WITHDRAWN_HEARING_FEE, null);
            }
        };
    }
}
