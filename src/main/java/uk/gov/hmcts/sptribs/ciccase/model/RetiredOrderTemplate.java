package uk.gov.hmcts.sptribs.ciccase.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

@Getter
@AllArgsConstructor
public enum RetiredOrderTemplate implements HasLabel {

    @JsonProperty("CIC3_Rule_27")
    CIC3_RULE_27("CIC3 - Rule 27", "CIC3_Rule_27");

    private final String label;
    private String id;
}
