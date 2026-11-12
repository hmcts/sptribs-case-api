package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Where the application fee stands.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsApplicationFeeStatus implements HasLabel {

    NOT_APPLICABLE("No fee payable"),

    DUE("Fee due"),

    PAID("Paid"),

    HELP_WITH_FEES("Help with fees"),

    NOT_PAID("Not paid");

    private final String label;
}
