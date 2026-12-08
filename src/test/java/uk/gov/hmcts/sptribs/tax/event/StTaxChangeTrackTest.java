package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingStatementOfCase;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.WithRegistrar;
import static uk.gov.hmcts.sptribs.tax.model.StTaxTrack.BASIC;
import static uk.gov.hmcts.sptribs.tax.model.StTaxTrack.COMPLEX;
import static uk.gov.hmcts.sptribs.tax.model.StTaxTrack.DEFAULT_PAPER;
import static uk.gov.hmcts.sptribs.tax.model.StTaxTrack.STANDARD;

class StTaxChangeTrackTest {

    private static final LocalDate ACKNOWLEDGED = LocalDate.of(2026, 11, 2);

    private final StTaxChangeTrack event = new StTaxChangeTrack();

    @Test
    void shouldGoToListingWhenChangedToBasic() {
        final var response = change(STANDARD, BASIC, false, AwaitingStatementOfCase);

        assertMovesTo(response, ReadyToList);
        assertThat(response.getData().getCategorisation().getSocDueDate()).isNull();
    }

    @Test
    void shouldGoToListingWhenChangedToBasicAfterTheStatementOfCase() {
        assertMovesTo(change(STANDARD, BASIC, true, WithRegistrar), ReadyToList);
    }

    @Test
    void shouldWaitForTheStatementOfCaseOnDefaultPaperAndRecomputeTheDueDate() {
        final var response = change(STANDARD, DEFAULT_PAPER, false, AwaitingStatementOfCase);

        assertMovesTo(response, AwaitingStatementOfCase);
        assertThat(response.getData().getCategorisation().getSocDueDate()).isEqualTo(ACKNOWLEDGED.plusDays(42));
    }

    @Test
    void shouldWaitForTheStatementOfCaseOnStandardAndRecomputeTheDueDate() {
        final var response = change(DEFAULT_PAPER, STANDARD, false, AwaitingStatementOfCase);

        assertMovesTo(response, AwaitingStatementOfCase);
        assertThat(response.getData().getCategorisation().getSocDueDate()).isEqualTo(ACKNOWLEDGED.plusDays(60));
    }

    @Test
    void shouldWaitForTheStatementOfCaseOnComplexAndRecomputeTheDueDate() {
        final var response = change(BASIC, COMPLEX, false, ReadyToList);

        assertMovesTo(response, AwaitingStatementOfCase);
        assertThat(response.getData().getCategorisation().getSocDueDate()).isEqualTo(ACKNOWLEDGED.plusDays(60));
    }

    @Test
    void shouldDecideOnThePapersWhenChangedToDefaultPaperAfterTheStatementOfCase() {
        assertMovesTo(change(STANDARD, DEFAULT_PAPER, true, WithRegistrar), AwaitingDecision);
    }

    @Test
    void shouldGoToTheRegistrarWhenChangedToStandardAfterTheStatementOfCase() {
        assertMovesTo(change(DEFAULT_PAPER, STANDARD, true, ReadyToList), WithRegistrar);
    }

    @Test
    void shouldGoToTheRegistrarWhenChangedToComplexAfterTheStatementOfCase() {
        assertMovesTo(change(STANDARD, COMPLEX, true, WithRegistrar), WithRegistrar);
    }

    @Test
    void shouldClearTheBundleDateWhenLeavingBasic() {
        final StTaxCaseData data = data(STANDARD, false);
        data.getCategorisation().setHmrcBundleDueDate(LocalDate.of(2027, 1, 1));

        final var response = event.aboutToSubmit(caseIn(ReadyToList, data), caseIn(ReadyToList, data(BASIC, false)));

        assertThat(response.getData().getCategorisation().getHmrcBundleDueDate()).isNull();
    }

    @Test
    void shouldRefuseToChangeToTheTrackTheCaseIsAlreadyOn() {
        assertRefused(change(STANDARD, STANDARD, false, AwaitingStatementOfCase));
    }

    @Test
    void shouldRefuseWithoutANewTrack() {
        assertRefused(change(STANDARD, null, false, AwaitingStatementOfCase));
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> change(
        final StTaxTrack from, final StTaxTrack to, final boolean socRecorded, final StTaxState state) {
        return event.aboutToSubmit(caseIn(state, data(to, socRecorded)), caseIn(state, data(from, socRecorded)));
    }

    private static StTaxCaseData data(final StTaxTrack track, final boolean socRecorded) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getCategorisation().setTrack(track);
        data.getCategorisation().setAcknowledgementDate(ACKNOWLEDGED);
        if (socRecorded) {
            data.getStatementOfCase().setReceivedDate(LocalDate.of(2026, 12, 1));
        }
        return data;
    }
}
