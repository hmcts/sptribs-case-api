package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * The tribunal's decision.
 */
@Getter
@AllArgsConstructor
public enum StTaxDecisionOutcome implements HasLabel {

    ALLOWED("Allowed"),

    DISMISSED("Dismissed"),

    ALLOWED_IN_PART("Allowed in part"),

    STRUCK_OUT("Struck out");

    private final String label;
}
