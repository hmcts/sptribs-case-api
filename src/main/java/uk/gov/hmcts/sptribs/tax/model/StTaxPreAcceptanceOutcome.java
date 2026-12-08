package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Result of the pre-acceptance check.
 */
@Getter
@AllArgsConstructor
public enum StTaxPreAcceptanceOutcome implements HasLabel {

    ACCEPT("Accept"),

    RETURN("Return to the appellant");

    private final String label;
}
