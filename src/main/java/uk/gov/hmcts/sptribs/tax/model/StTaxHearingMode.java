package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * How the appellant wants the case decided.
 */
@Getter
@AllArgsConstructor
public enum StTaxHearingMode implements HasLabel {

    PAPER("On the papers"),

    ORAL("At an oral hearing");

    private final String label;
}
