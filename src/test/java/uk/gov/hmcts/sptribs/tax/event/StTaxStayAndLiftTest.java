package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Stayed;

class StTaxStayAndLiftTest {

    private final StTaxStayCase stay = new StTaxStayCase();
    private final StTaxLiftStay lift = new StTaxLiftStay();

    @ParameterizedTest
    @EnumSource(value = StTaxState.class,
        names = {"Accepted", "AwaitingStatementOfCase", "WithRegistrar", "ReadyToList", "Listed"})
    void shouldStoreTheStateAndReturnToItWhenTheStayIsLifted(final StTaxState state) {
        final StTaxCaseData data = StTaxCaseData.builder().build();

        // As CCD calls it: details already in the post-state, beforeDetails in the state being left.
        final var stayed = stay.aboutToSubmit(caseIn(Stayed, data), caseIn(state, data));

        assertMovesTo(stayed, Stayed);
        assertThat(stayed.getData().getStay().getPreviousState()).isEqualTo(state.getName());

        final var lifted = lift.aboutToSubmit(caseIn(Stayed, stayed.getData()), caseIn(Stayed, stayed.getData()));

        assertMovesTo(lifted, state);
        assertThat(lifted.getData().getStay().getPreviousState()).isNull();
    }

    @Test
    void shouldRefuseToLiftAStayWhoseStateIsNotKnown() {
        final StTaxCaseData data = StTaxCaseData.builder().build();

        assertRefused(lift.aboutToSubmit(caseIn(Stayed, data), caseIn(Stayed, data)));

        data.getStay().setPreviousState("NotAState");
        assertRefused(lift.aboutToSubmit(caseIn(Stayed, data), caseIn(Stayed, data)));
    }
}
