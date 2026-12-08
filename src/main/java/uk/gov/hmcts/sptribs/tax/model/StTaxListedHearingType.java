package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * How a listed hearing is held.
 */
@Getter
@AllArgsConstructor
public enum StTaxListedHearingType implements HasLabel {

    ORAL("Oral hearing"),

    VIDEO("Video hearing"),

    PAPER("Paper hearing");

    private final String label;
}
