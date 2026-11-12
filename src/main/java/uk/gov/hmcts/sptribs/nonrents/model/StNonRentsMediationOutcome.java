package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * The outcome of tribunal mediation.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsMediationOutcome implements HasLabel {

    SETTLED("Settled"),

    NOT_SETTLED("Not settled");

    private final String label;
}
