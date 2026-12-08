package uk.gov.hmcts.sptribs.tax.model;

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
 * The pre-acceptance checklist and its outcome.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxPreAcceptance {

    @JsonProperty("DecisionAttached")
    @CCD(
        label = "Is the decision appealed against attached?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo decisionAttached;

    @JsonProperty("RepProperlyAppointed")
    @CCD(
        label = "Is the representative properly appointed?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo repProperlyAppointed;

    @JsonProperty("InTime")
    @CCD(
        label = "Was the appeal lodged in time?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo inTime;

    @JsonProperty("LateReasonsProvided")
    @CCD(
        label = "Have reasons for the late appeal been provided?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo lateReasonsProvided;

    @JsonProperty("HardshipDealtWith")
    @CCD(
        label = "Has hardship been dealt with?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo hardshipDealtWith;

    @JsonProperty("Outcome")
    @CCD(
        label = "Outcome of the check",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxPreAcceptanceOutcome",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxPreAcceptanceOutcome outcome;

    @JsonProperty("MissingInformation")
    @CCD(
        label = "What is missing or incomplete?",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String missingInformation;
}
