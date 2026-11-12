package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplication;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplicationFeeStatus;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsFees;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;
import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.reject;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Submitted;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Vetting;

/**
 * {@code validate-application} — Submitted to AwaitingFee or Vetting.
 *
 * <p>The administrator confirms the application is not a duplicate and records where the
 * application fee stands. A fee still due sends a notice to pay and waits for it; anything
 * else goes straight to vetting.
 */
@Component
public class StNonRentsValidateApplication implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("validate-application")
            .forStateTransition(Submitted, EnumSet.of(AwaitingFee, Vetting))
            .name("Validate application")
            .description("Check for duplicates and record the application fee")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("validateApplicationPage")
                .pageLabel("Validate application")
                .complex(StNonRentsCaseData::getApplication)
                    .mandatory(StNonRentsApplication::getDuplicateCheckDone)
                    .done()
                .complex(StNonRentsCaseData::getFees)
                    .readonly(StNonRentsFees::getApplicationFeeAmount)
                    .mandatory(StNonRentsFees::getApplicationFeeStatus)
                    .mandatory(StNonRentsFees::getHelpWithFeesReference, "feeApplicationFeeStatus=\"HELP_WITH_FEES\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        if (data.getApplication().getDuplicateCheckDone() != YesOrNo.YES) {
            return reject(data, "Complete the duplicate application check before validating the application");
        }

        final StNonRentsFees fees = data.getFees();
        final StNonRentsApplicationFeeStatus status = fees.getApplicationFeeStatus();
        if (status == StNonRentsApplicationFeeStatus.NOT_PAID) {
            return reject(data, "An application fee cannot be recorded as not paid until a notice to pay has been sent");
        }
        if (status == StNonRentsApplicationFeeStatus.DUE) {
            fees.setNoticeToPayDate(LocalDate.now());
            return moveTo(data, AwaitingFee);
        }
        return moveTo(data, Vetting);
    }
}
