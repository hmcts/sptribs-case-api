package uk.gov.hmcts.sptribs.tax;

import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

/**
 * Builds the case details a Tax callback receives.
 */
public final class StTaxCallbackTestUtil {

    private StTaxCallbackTestUtil() {
    }

    public static CaseDetails<StTaxCaseData, StTaxState> caseIn(final StTaxState state,
                                                                          final StTaxCaseData data) {
        final CaseDetails<StTaxCaseData, StTaxState> details = new CaseDetails<>();
        details.setId(1_700_000_000_000_000L);
        details.setState(state);
        details.setData(data);
        return details;
    }
}
