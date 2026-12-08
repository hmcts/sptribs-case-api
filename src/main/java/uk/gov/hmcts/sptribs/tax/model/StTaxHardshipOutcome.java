package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * HMRC's answer to a hardship application.
 */
@Getter
@AllArgsConstructor
public enum StTaxHardshipOutcome implements HasLabel {

    GRANTED("Granted"),

    REFUSED("Refused"),

    AWAITING_DECISION("Awaiting HMRC decision");

    private final String label;
}
