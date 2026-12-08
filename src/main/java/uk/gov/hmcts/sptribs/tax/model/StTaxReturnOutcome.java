package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * What happened to a returned appeal.
 */
@Getter
@AllArgsConstructor
public enum StTaxReturnOutcome implements HasLabel {

    INFORMATION_RECEIVED("Information received"),

    NOT_PURSUED("Not pursued");

    private final String label;
}
