package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * The body whose decision is appealed.
 */
@Getter
@AllArgsConstructor
public enum StTaxRespondent implements HasLabel {

    HMRC("HMRC"),

    BORDER_FORCE("Border Force"),

    NCA("National Crime Agency"),

    OTHER("Other");

    private final String label;
}
