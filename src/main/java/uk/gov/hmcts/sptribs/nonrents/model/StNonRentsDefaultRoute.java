package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * How an application type is normally determined, before a judge gives directions.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsDefaultRoute implements HasLabel {

    ORAL("Oral hearing"),

    PAPER("Paper determination");

    private final String label;
}
