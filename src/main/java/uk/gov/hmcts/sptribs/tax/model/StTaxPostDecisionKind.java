package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * What is applied for after a decision.
 */
@Getter
@AllArgsConstructor
public enum StTaxPostDecisionKind implements HasLabel {

    SET_ASIDE("Set aside the decision"),

    PERMISSION_TO_APPEAL("Permission to appeal");

    private final String label;
}
