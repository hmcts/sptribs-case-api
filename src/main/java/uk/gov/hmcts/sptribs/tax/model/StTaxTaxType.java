package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Whether the tax is direct or indirect.
 */
@Getter
@AllArgsConstructor
public enum StTaxTaxType implements HasLabel {

    DIRECT("Direct tax"),

    INDIRECT("Indirect tax");

    private final String label;
}
