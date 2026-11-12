package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Where the hearing fee stands. Only oral hearings with a hearing fee reach DUE.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsHearingFeeStatus implements HasLabel {

    NOT_APPLICABLE("No hearing fee payable"),

    DUE("Hearing fee due"),

    PAID("Paid"),

    NOT_PAID("Not paid");

    private final String label;
}
