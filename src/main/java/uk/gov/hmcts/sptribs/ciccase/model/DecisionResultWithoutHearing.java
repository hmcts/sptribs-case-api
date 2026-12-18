package uk.gov.hmcts.sptribs.ciccase.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

/**
 * Outcome of a decision issued without a hearing.
 */
@Getter
@AllArgsConstructor
public enum DecisionResultWithoutHearing implements HasLabel {

    @JsonProperty("Allowed")
    ALLOWED("Allowed"),

    @JsonProperty("Refused")
    REFUSED("Refused");

    private final String label;
}
