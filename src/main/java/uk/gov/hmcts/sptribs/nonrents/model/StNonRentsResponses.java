package uk.gov.hmcts.sptribs.nonrents.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedRadioList;
import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * What the parties sent back in answer to the directions.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsResponses {

    @JsonProperty("Outcome")
    @CCD(
        label = "Responses outcome",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsResponsesOutcome",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsResponsesOutcome outcome;

    @JsonProperty("CaseContinues")
    @CCD(
        label = "Can the case continue to a hearing without further directions?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo caseContinues;

    @JsonProperty("Notes")
    @CCD(
        label = "Notes",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String notes;
}
