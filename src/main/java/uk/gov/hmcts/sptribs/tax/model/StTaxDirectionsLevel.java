package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * How much case management the registrar gives.
 */
@Getter
@AllArgsConstructor
public enum StTaxDirectionsLevel implements HasLabel {

    LOW_END("Low-end directions"),

    HIGH_END("High-end directions");

    private final String label;
}
