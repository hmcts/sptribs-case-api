package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Whether the tribunal has jurisdiction to decide the application.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsJurisdictionDecision implements HasLabel {

    VALID("Valid application"),

    NOT_VALID("Not valid: outside the tribunal's jurisdiction");

    private final String label;
}
