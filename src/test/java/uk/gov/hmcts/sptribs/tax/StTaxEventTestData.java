package uk.gov.hmcts.sptribs.tax;

import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Assertions on callback responses shared by the Tax event tests.
 */
public final class StTaxEventTestData {

    private StTaxEventTestData() {
    }

    public static void assertMovesTo(final AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> response,
                                     final StTaxState state) {
        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getState()).isEqualTo(state);
    }

    public static void assertRefused(final AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> response) {
        assertThat(response.getErrors()).isNotEmpty();
        assertThat(response.getState()).isNull();
    }
}
