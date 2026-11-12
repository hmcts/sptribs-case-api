package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * The tribunal's decision on the application.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsDecisionOutcome implements HasLabel {

    DETERMINED("Determined"),

    DISMISSED("Dismissed"),

    STRUCK_OUT("Struck out");

    private final String label;
}
