package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.tax.model.StTaxAppealSubject;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Accepted;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingStatementOfCase;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

class StTaxCategoriseAndAcknowledgeTest {

    private final StTaxCategoriseAndAcknowledge event = new StTaxCategoriseAndAcknowledge();

    @ParameterizedTest
    @CsvSource({
        "LATE_FILING_PENALTY, 20000, DEFAULT_PAPER",
        "LATE_FILING_PENALTY, 200000, DEFAULT_PAPER",
        "LATE_FILING_PENALTY, 200001, BASIC",
        "LATE_PAYMENT_PENALTY, 150000, DEFAULT_PAPER",
        "LATE_PAYMENT_PENALTY, 500000, BASIC",
        "VAT_DEFAULT_SURCHARGE, 10000, BASIC",
        "VAT_DEFAULT_SURCHARGE, 9000000, BASIC",
        "INACCURACY_PENALTY, 10000, BASIC",
        "TAX_ASSESSMENT, 10000, STANDARD",
        "TAX_ASSESSMENT, 9000000, STANDARD",
        "RESTORATION, 10000, STANDARD"})
    void shouldSuggestTheTrackFromTheSubjectAndAmount(final StTaxAppealSubject subject, final String amount,
                                                      final StTaxTrack expected) {
        final var response = start(subject, amount, null);

        assertThat(response.getData().getCategorisation().getTrack()).isEqualTo(expected);
    }

    @Test
    void shouldLeaveTheTrackEmptyForOtherAppeals() {
        assertThat(start(StTaxAppealSubject.OTHER, "10000", null).getData().getCategorisation().getTrack()).isNull();
    }

    @Test
    void shouldLeaveTheTrackEmptyWhenThereIsNoSubject() {
        assertThat(start(null, null, null).getData().getCategorisation().getTrack()).isNull();
    }

    @Test
    void shouldLeaveAPenaltyWithNoAmountForTheClerk() {
        assertThat(start(StTaxAppealSubject.LATE_FILING_PENALTY, null, null).getData().getCategorisation().getTrack())
            .isNull();
    }

    @Test
    void shouldNotOverwriteATrackAlreadyChosen() {
        final var response = start(StTaxAppealSubject.TAX_ASSESSMENT, "10000", StTaxTrack.COMPLEX);

        assertThat(response.getData().getCategorisation().getTrack()).isEqualTo(StTaxTrack.COMPLEX);
    }

    @Test
    void shouldWaitFor42DaysOnTheDefaultPaperTrack() {
        final var response = submit(StTaxTrack.DEFAULT_PAPER);

        assertMovesTo(response, AwaitingStatementOfCase);
        assertThat(response.getData().getCategorisation().getAcknowledgementDate()).isEqualTo(LocalDate.now());
        assertThat(response.getData().getCategorisation().getSocDueDate()).isEqualTo(LocalDate.now().plusDays(42));
    }

    @Test
    void shouldWaitFor60DaysOnTheStandardTrack() {
        final var response = submit(StTaxTrack.STANDARD);

        assertMovesTo(response, AwaitingStatementOfCase);
        assertThat(response.getData().getCategorisation().getSocDueDate()).isEqualTo(LocalDate.now().plusDays(60));
    }

    @Test
    void shouldWaitFor60DaysOnTheComplexTrack() {
        final var response = submit(StTaxTrack.COMPLEX);

        assertMovesTo(response, AwaitingStatementOfCase);
        assertThat(response.getData().getCategorisation().getSocDueDate()).isEqualTo(LocalDate.now().plusDays(60));
    }

    @Test
    void shouldGoStraightToListingOnTheBasicTrackWithNoStatementOfCase() {
        final var response = submit(StTaxTrack.BASIC);

        assertMovesTo(response, ReadyToList);
        assertThat(response.getData().getCategorisation().getAcknowledgementDate()).isEqualTo(LocalDate.now());
        assertThat(response.getData().getCategorisation().getSocDueDate()).isNull();
    }

    @Test
    void shouldRefuseWithoutATrack() {
        assertRefused(submit(null));
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> start(
        final StTaxAppealSubject subject, final String amount, final StTaxTrack track) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getAppeal().setAppealSubject(subject);
        data.getAppeal().setAmountInDispute(amount);
        data.getCategorisation().setTrack(track);
        return event.aboutToStart(caseIn(Accepted, data));
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> submit(final StTaxTrack track) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getCategorisation().setTrack(track);
        return event.aboutToSubmit(caseIn(Accepted, data), caseIn(Accepted, data));
    }
}
