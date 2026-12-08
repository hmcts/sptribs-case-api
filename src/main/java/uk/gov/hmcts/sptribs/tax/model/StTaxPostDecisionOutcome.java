package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * A judge's ruling on a post-decision application.
 */
@Getter
@AllArgsConstructor
public enum StTaxPostDecisionOutcome implements HasLabel {

    GRANTED("Granted"),

    REFUSED("Refused");

    private final String label;
}
