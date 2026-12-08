package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxHearingOutcome;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Listed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

class StTaxRecordHearingTest {

    private final StTaxRecordHearing event = new StTaxRecordHearing();

    @Test
    void shouldAwaitTheDecisionWhenTheCaseWasHeard() {
        assertMovesTo(submit(StTaxHearingOutcome.HEARD), AwaitingDecision);
    }

    @Test
    void shouldRelistAnAdjournedHearing() {
        assertMovesTo(submit(StTaxHearingOutcome.ADJOURNED), ReadyToList);
    }

    @Test
    void shouldRelistAPostponedHearing() {
        assertMovesTo(submit(StTaxHearingOutcome.POSTPONED), ReadyToList);
    }

    @Test
    void shouldRefuseWithoutAnOutcome() {
        assertRefused(submit(null));
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> submit(final StTaxHearingOutcome outcome) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getHearingRecord().setOutcome(outcome);
        return event.aboutToSubmit(caseIn(Listed, data), caseIn(Listed, data));
    }
}
