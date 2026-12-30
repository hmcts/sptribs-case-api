package uk.gov.hmcts.sptribs.ciccase.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import uk.gov.hmcts.ccd.sdk.api.HasLabel;

@Getter
@AllArgsConstructor
public enum RetiredDecisionTemplate implements HasLabel {

    @JsonProperty("CIC11 - Strike Out Decision Notice")
    STRIKE_OUT_DECISION_NOTICE("CIC11 - Strike Out Decision Notice",
        "ST-CIC-DEC-ENG-CIC11_Strike_Decision_Notice");

    private final String label;
    private final String id;
}
