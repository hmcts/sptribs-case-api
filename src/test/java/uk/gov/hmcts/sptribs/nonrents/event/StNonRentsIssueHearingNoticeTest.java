package uk.gov.hmcts.sptribs.nonrents.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDeterminationRoute;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDeterminationRoute.ORAL_HEARING;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDeterminationRoute.PAPER;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeStatus.DUE;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingFeeStatus.NOT_APPLICABLE;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingHearingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.ReadyForHearing;

class StNonRentsIssueHearingNoticeTest {

    private static final LocalDate HEARING_DATE = LocalDate.of(2027, 2, 1);

    private final StNonRentsIssueHearingNotice event = new StNonRentsIssueHearingNotice();

    @Test
    void shouldNeedDirectionsWhenThereIsNoDateToGiveNoticeOf() {
        final StNonRentsCaseData data = data(ORAL_HEARING, "22700");

        final var response = submit(data);

        assertThat(response.getState()).isEqualTo(AwaitingDirections);
        assertThat(response.getData().getReferral().getReferredFromState()).isEqualTo("CasePreparation");
    }

    @ParameterizedTest
    @EnumSource(value = StNonRentsDeterminationRoute.class, names = {"ORAL_HEARING", "INSPECTION_AND_HEARING"})
    void shouldRequestTheHearingFeeForAnOralHearingThatCarriesOne(final StNonRentsDeterminationRoute route) {
        final StNonRentsCaseData data = data(route, "22700");
        data.getHearing().setHearingDate(HEARING_DATE);

        final var response = submit(data);

        assertThat(response.getState()).isEqualTo(AwaitingHearingFee);
        assertThat(response.getData().getFees().getHearingFeeStatus()).isEqualTo(DUE);
        assertThat(response.getData().getFees().getHearingFeeRequestedDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void shouldAcceptAProvisionalDateFromTheDirections() {
        final StNonRentsCaseData data = data(ORAL_HEARING, "22700");
        data.getDirections().setProvisionalHearingDate(HEARING_DATE);

        assertThat(submit(data).getState()).isEqualTo(AwaitingHearingFee);
    }

    @Test
    void shouldBeReadyForHearingWhenTheApplicationTypeHasNoHearingFee() {
        final StNonRentsCaseData data = data(ORAL_HEARING, "0");
        data.getHearing().setHearingDate(HEARING_DATE);

        final var response = submit(data);

        assertThat(response.getState()).isEqualTo(ReadyForHearing);
        assertThat(response.getData().getFees().getHearingFeeStatus()).isEqualTo(NOT_APPLICABLE);
    }

    @Test
    void shouldBeReadyForHearingOnPaperWhateverTheFee() {
        final StNonRentsCaseData data = data(PAPER, "22700");
        data.getHearing().setHearingDate(HEARING_DATE);

        final var response = submit(data);

        assertThat(response.getState()).isEqualTo(ReadyForHearing);
        assertThat(response.getData().getFees().getHearingFeeStatus()).isEqualTo(NOT_APPLICABLE);
    }

    private static StNonRentsCaseData data(final StNonRentsDeterminationRoute route, final String hearingFee) {
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getDirections().setDeterminationRoute(route);
        data.getFees().setHearingFeeAmount(hearingFee);
        return data;
    }

    private AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> submit(final StNonRentsCaseData data) {
        return event.aboutToSubmit(caseIn(CasePreparation, data), caseIn(CasePreparation, data));
    }
}
