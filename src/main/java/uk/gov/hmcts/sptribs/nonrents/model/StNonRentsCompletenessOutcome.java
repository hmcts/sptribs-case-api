package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Whether the application has everything the tribunal needs to vet it.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsCompletenessOutcome implements HasLabel {

    COMPLETE("Complete"),

    MISSING_INFORMATION("Information is missing");

    private final String label;
}
