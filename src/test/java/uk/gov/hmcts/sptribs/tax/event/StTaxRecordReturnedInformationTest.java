package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxDisposal;
import uk.gov.hmcts.sptribs.tax.model.StTaxReturnOutcome;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Closed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Received;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Returned;

class StTaxRecordReturnedInformationTest {

    private final StTaxRecordReturnedInformation event = new StTaxRecordReturnedInformation();

    @Test
    void shouldGoBackToReceivedWhenTheInformationArrives() {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getReturned().setOutcome(StTaxReturnOutcome.INFORMATION_RECEIVED);

        assertMovesTo(submit(data), Received);
    }

    @Test
    void shouldCloseAsReturnedAndNotPursuedWhenNothingComesBack() {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getReturned().setOutcome(StTaxReturnOutcome.NOT_PURSUED);

        final var response = submit(data);

        assertMovesTo(response, Closed);
        assertThat(response.getData().getClosure().getDisposalType()).isEqualTo(StTaxDisposal.RETURNED_NOT_PURSUED);
        assertThat(response.getData().getClosure().getClosedDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void shouldRefuseWithoutAnOutcome() {
        assertRefused(submit(StTaxCaseData.builder().build()));
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> submit(final StTaxCaseData data) {
        return event.aboutToSubmit(caseIn(Returned, data), caseIn(Returned, data));
    }
}
