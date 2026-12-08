package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * The track decides the route a case takes.
 */
@Getter
@AllArgsConstructor
public enum StTaxTrack implements HasLabel {

    DEFAULT_PAPER("Default paper"),

    BASIC("Basic"),

    STANDARD("Standard"),

    COMPLEX("Complex");

    private final String label;
}
