package uk.gov.hmcts.sptribs.nonrents.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeAction;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeStatus;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.DEEMED_WITHDRAWN_HEARING_FEE;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeAction.NOT_PAID;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeAction.PAID;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeAction.SEND_REMINDER;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingHearingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.ReadyForHearing;

class StNonRentsRecordHearingFeeTest {

    private static final LocalDate REMINDED = LocalDate.of(2026, 11, 1);

    private final StNonRentsRecordHearingFee event = new StNonRentsRecordHearingFee();

    @Test
    void shouldBeReadyForHearingOncePaid() {
        final var response = submit(PAID, null);

        assertThat(response.getState()).isEqualTo(ReadyForHearing);
        assertThat(response.getData().getFees().getHearingFeeStatus()).isEqualTo(StNonRentsHearingFeeStatus.PAID);
    }

    @Test
    void shouldStayAwaitingTheFeeAndRecordTheReminder() {
        final var response = submit(SEND_REMINDER, null);

        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getState()).isEqualTo(AwaitingHearingFee);
        assertThat(response.getData().getFees().getHearingFeeReminderDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void shouldDeemTheApplicationWithdrawnWhenStillUnpaidAfterAReminder() {
        final var response = submit(NOT_PAID, REMINDED);

        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getState()).isEqualTo(Closed);
        assertThat(response.getData().getFees().getHearingFeeStatus()).isEqualTo(StNonRentsHearingFeeStatus.NOT_PAID);
        assertThat(response.getData().getClosure().getReason()).isEqualTo(DEEMED_WITHDRAWN_HEARING_FEE);
    }

    @Test
    void shouldRefuseToCloseForAnUnpaidFeeBeforeAReminderHasBeenSent() {
        final var response = submit(NOT_PAID, null);

        assertThat(response.getErrors()).hasSize(1);
        assertThat(response.getState()).isNull();
        assertThat(response.getData().getClosure().getReason()).isNull();
    }

    private AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> submit(
        final StNonRentsHearingFeeAction action, final LocalDate reminderDate) {
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getFees().setHearingFeeAction(action);
        data.getFees().setHearingFeeReminderDate(reminderDate);
        return event.aboutToSubmit(caseIn(AwaitingHearingFee, data), caseIn(AwaitingHearingFee, data));
    }
}
