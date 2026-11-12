package uk.gov.hmcts.sptribs.nonrents;

import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

/**
 * Builds the case details a Non-Rents callback receives.
 */
public final class StNonRentsCallbackTestUtil {

    private StNonRentsCallbackTestUtil() {
    }

    public static CaseDetails<StNonRentsCaseData, StNonRentsState> caseIn(final StNonRentsState state,
                                                                          final StNonRentsCaseData data) {
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details = new CaseDetails<>();
        details.setId(1_700_000_000_000_000L);
        details.setState(state);
        details.setData(data);
        return details;
    }
}
