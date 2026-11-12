package uk.gov.hmcts.sptribs.nonrents.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplicationFeeStatus;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.DEEMED_WITHDRAWN_APPLICATION_FEE;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Vetting;

class StNonRentsRecordApplicationFeeTest {

    private final StNonRentsRecordApplicationFee event = new StNonRentsRecordApplicationFee();

    @ParameterizedTest
    @EnumSource(value = StNonRentsApplicationFeeStatus.class, names = {"PAID", "HELP_WITH_FEES"})
    void shouldMoveToVettingOncePaid(final StNonRentsApplicationFeeStatus status) {
        final var response = submit(status);

        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getState()).isEqualTo(Vetting);
    }

    @Test
    void shouldDeemTheApplicationWithdrawnWhenTheFeeIsNotPaid() {
        final var response = submit(StNonRentsApplicationFeeStatus.NOT_PAID);

        assertThat(response.getState()).isEqualTo(Closed);
        assertThat(response.getData().getClosure().getReason()).isEqualTo(DEEMED_WITHDRAWN_APPLICATION_FEE);
        assertThat(response.getData().getClosure().getClosedDate()).isEqualTo(LocalDate.now());
    }

    @ParameterizedTest
    @EnumSource(value = StNonRentsApplicationFeeStatus.class, names = {"DUE", "NOT_APPLICABLE"})
    void shouldRefuseAnAnswerThatDoesNotSettleTheNoticeToPay(final StNonRentsApplicationFeeStatus status) {
        final var response = submit(status);

        assertThat(response.getErrors()).hasSize(1);
        assertThat(response.getState()).isNull();
    }

    private AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> submit(
        final StNonRentsApplicationFeeStatus status) {
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getFees().setApplicationFeeStatus(status);
        return event.aboutToSubmit(caseIn(AwaitingFee, data), caseIn(AwaitingFee, data));
    }
}
