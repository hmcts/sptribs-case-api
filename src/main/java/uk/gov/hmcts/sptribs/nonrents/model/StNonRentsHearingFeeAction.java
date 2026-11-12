package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * What the caseworker is recording against an outstanding hearing fee.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsHearingFeeAction implements HasLabel {

    PAID("The hearing fee has been paid"),

    SEND_REMINDER("Send a reminder"),

    NOT_PAID("Not paid after a reminder");

    private final String label;
}
