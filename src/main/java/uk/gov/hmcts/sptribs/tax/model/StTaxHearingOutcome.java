package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * What happened at a listed hearing.
 */
@Getter
@AllArgsConstructor
public enum StTaxHearingOutcome implements HasLabel {

    HEARD("Heard"),

    ADJOURNED("Adjourned"),

    POSTPONED("Postponed");

    private final String label;
}
