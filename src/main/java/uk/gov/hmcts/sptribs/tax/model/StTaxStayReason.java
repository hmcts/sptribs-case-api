package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Why the case is stayed (a GLiMR clock stop).
 */
@Getter
@AllArgsConstructor
public enum StTaxStayReason implements HasLabel {

    LEAD_CASE_RULE_18("Awaiting a lead case (Rule 18)"),

    ADR("Alternative dispute resolution"),

    OTHER("Other");

    private final String label;
}
