package uk.gov.hmcts.sptribs.tax.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedRadioList;
import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * Directions given for the case.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxDirections {

    @JsonProperty("Level")
    @CCD(
        label = "Level of directions",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxDirectionsLevel",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxDirectionsLevel level;

    @JsonProperty("Text")
    @CCD(
        label = "Directions",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String text;

    @JsonProperty("TimeEstimate")
    @CCD(
        label = "Hearing time estimate",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String timeEstimate;
}
