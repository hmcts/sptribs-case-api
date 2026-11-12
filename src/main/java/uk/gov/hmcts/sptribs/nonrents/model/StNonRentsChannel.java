package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * How the application reached the tribunal.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsChannel implements HasLabel {

    DIGITAL("Online"),

    PAPER("Paper form"),

    COUNTY_COURT_TRANSFER("Transferred from the county court");

    private final String label;
}
