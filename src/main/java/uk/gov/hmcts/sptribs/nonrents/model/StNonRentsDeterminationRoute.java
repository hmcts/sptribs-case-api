package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * How the judge directs the application to be determined.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsDeterminationRoute implements HasLabel {

    PAPER("Paper determination"),

    ORAL_HEARING("Oral hearing"),

    INSPECTION_AND_HEARING("Inspection and hearing");

    private final String label;
}
