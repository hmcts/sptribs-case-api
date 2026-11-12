package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsFees;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.close;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.reject;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.DEEMED_WITHDRAWN_APPLICATION_FEE;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Vetting;

/**
 * {@code record-application-fee} — AwaitingFee to Vetting, or Closed.
 *
 * <p>Records the answer to the notice to pay. A fee that is still not paid deems the
 * application withdrawn.
 */
@Component
public class StNonRentsRecordApplicationFee implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("record-application-fee")
            .forStateTransition(AwaitingFee, EnumSet.of(Vetting, Closed))
            .name("Record application fee")
            .description("Record whether the application fee has been paid")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("recordApplicationFeePage")
                .pageLabel("Application fee")
                .complex(StNonRentsCaseData::getFees)
                    .readonly(StNonRentsFees::getApplicationFeeAmount)
                    .readonly(StNonRentsFees::getNoticeToPayDate)
                    .mandatory(StNonRentsFees::getApplicationFeeStatus)
                    .mandatory(StNonRentsFees::getHelpWithFeesReference, "feeApplicationFeeStatus=\"HELP_WITH_FEES\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        return switch (data.getFees().getApplicationFeeStatus()) {
            case PAID, HELP_WITH_FEES -> moveTo(data, Vetting);
            case NOT_PAID -> close(data, DEEMED_WITHDRAWN_APPLICATION_FEE, null);
            default -> reject(data, "Record the fee as paid, paid by help with fees, or not paid");
        };
    }
}
