package uk.gov.hmcts.sptribs.nonrents.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplicationFeeStatus;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Submitted;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Vetting;

class StNonRentsValidateApplicationTest {

    private final StNonRentsValidateApplication event = new StNonRentsValidateApplication();

    @Test
    void shouldAwaitTheFeeAndSendANoticeToPayWhenTheFeeIsDue() {
        final var response = submit(YesOrNo.YES, StNonRentsApplicationFeeStatus.DUE);

        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getState()).isEqualTo(AwaitingFee);
        assertThat(response.getData().getFees().getNoticeToPayDate()).isEqualTo(LocalDate.now());
    }

    @ParameterizedTest
    @EnumSource(value = StNonRentsApplicationFeeStatus.class, names = {"NOT_APPLICABLE", "PAID", "HELP_WITH_FEES"})
    void shouldGoStraightToVettingWhenNoFeeIsOutstanding(final StNonRentsApplicationFeeStatus status) {
        final var response = submit(YesOrNo.YES, status);

        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getState()).isEqualTo(Vetting);
        assertThat(response.getData().getFees().getNoticeToPayDate()).isNull();
    }

    @Test
    void shouldRefuseToValidateBeforeTheDuplicateCheck() {
        final var response = submit(YesOrNo.NO, StNonRentsApplicationFeeStatus.PAID);

        assertThat(response.getErrors()).hasSize(1);
        assertThat(response.getState()).isNull();
    }

    @Test
    void shouldRefuseToRecordTheFeeAsNotPaidBeforeANoticeToPay() {
        final var response = submit(YesOrNo.YES, StNonRentsApplicationFeeStatus.NOT_PAID);

        assertThat(response.getErrors()).hasSize(1);
        assertThat(response.getState()).isNull();
    }

    private AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> submit(
        final YesOrNo duplicateCheckDone, final StNonRentsApplicationFeeStatus status) {
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getApplication().setDuplicateCheckDone(duplicateCheckDone);
        data.getFees().setApplicationFeeStatus(status);
        return event.aboutToSubmit(caseIn(Submitted, data), caseIn(Submitted, data));
    }
}
