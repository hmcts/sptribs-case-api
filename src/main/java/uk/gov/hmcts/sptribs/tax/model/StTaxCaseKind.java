package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Whether the case is an appeal against a decision or an application.
 */
@Getter
@AllArgsConstructor
public enum StTaxCaseKind implements HasLabel {

    APPEAL("Appeal"),

    APPLICATION("Application");

    private final String label;
}
