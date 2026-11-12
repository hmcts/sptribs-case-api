package uk.gov.hmcts.sptribs.nonrents.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * What happens when requested information has not arrived by the due date.
 */
@Getter
@AllArgsConstructor
public enum StNonRentsNoInformationAction implements HasLabel {

    REFER_TO_JUDGE("Refer to a judge"),

    CLOSE("Close the case");

    private final String label;
}
