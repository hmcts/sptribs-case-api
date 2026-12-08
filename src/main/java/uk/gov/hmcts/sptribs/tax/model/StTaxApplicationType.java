package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * The kind of application, where there is no decision being appealed.
 */
@Getter
@AllArgsConstructor
public enum StTaxApplicationType implements HasLabel {

    CLOSURE("Closure application"),

    POSTPONEMENT("Postponement application"),

    HARDSHIP("Hardship application"),

    SCHEDULE_36("Schedule 36 information application");

    private final String label;
}
