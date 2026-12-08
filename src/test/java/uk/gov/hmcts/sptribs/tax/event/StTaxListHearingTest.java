package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Listed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

class StTaxListHearingTest {

    private static final LocalDate HEARING = LocalDate.of(2027, 3, 15);

    private final StTaxListHearing event = new StTaxListHearing();

    @Test
    void shouldDueTheBasicBundle14DaysBeforeTheHearing() {
        final var response = list(StTaxTrack.BASIC);

        assertMovesTo(response, Listed);
        assertThat(response.getData().getCategorisation().getHmrcBundleDueDate()).isEqualTo(LocalDate.of(2027, 3, 1));
    }

    @ParameterizedTest
    @EnumSource(value = StTaxTrack.class, names = {"DEFAULT_PAPER", "STANDARD", "COMPLEX"})
    void shouldNotSetABundleDateOnOtherTracks(final StTaxTrack track) {
        final var response = list(track);

        assertMovesTo(response, Listed);
        assertThat(response.getData().getCategorisation().getHmrcBundleDueDate()).isNull();
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> list(final StTaxTrack track) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getCategorisation().setTrack(track);
        data.getListing().setHearingDate(HEARING);
        return event.aboutToSubmit(caseIn(ReadyToList, data), caseIn(ReadyToList, data));
    }
}
