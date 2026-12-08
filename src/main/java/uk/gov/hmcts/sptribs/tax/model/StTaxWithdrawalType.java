package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Whether a case ended by withdrawal or settlement.
 */
@Getter
@AllArgsConstructor
public enum StTaxWithdrawalType implements HasLabel {

    WITHDRAWN("Withdrawn"),

    SETTLED("Settled");

    private final String label;
}
