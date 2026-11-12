package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * How the application was heard.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsHearingType implements HasLabel {

    PAPER("Paper determination"),

    ORAL("Oral hearing"),

    INSPECTION("Inspection and hearing");

    private final String label;
}
