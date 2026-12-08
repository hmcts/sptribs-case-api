package uk.gov.hmcts.sptribs.tax.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * How a case ended, following GLiMR's disposal idea.
 */
@Getter
@AllArgsConstructor
public enum StTaxDisposal implements HasLabel {

    WITHDRAWN("Withdrawn"),

    SETTLED("Settled"),

    DECIDED("Decided"),

    STRUCK_OUT("Struck out"),

    RETURNED_NOT_PURSUED("Returned and not pursued"),

    PTA_REFUSED("Permission to appeal refused"),

    TRANSFERRED_TO_UPPER_TRIBUNAL("Transferred to the Upper Tribunal");

    private final String label;
}
