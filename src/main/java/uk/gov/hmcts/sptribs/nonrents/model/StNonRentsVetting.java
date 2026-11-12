package uk.gov.hmcts.sptribs.nonrents.model;

import com.fasterxml.jackson.annotation.JsonFormat;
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

import java.time.LocalDate;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedRadioList;
import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * Vetting: whether the application is complete, and whether the tribunal has jurisdiction.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsVetting {

    @JsonProperty("CompletenessOutcome")
    @CCD(
        label = "Is the application complete?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsCompletenessOutcome",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsCompletenessOutcome completenessOutcome;

    @JsonProperty("InformationRequested")
    @CCD(
        label = "Information requested",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String informationRequested;

    @JsonProperty("InformationDueDate")
    @CCD(
        label = "Information due by",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate informationDueDate;

    @JsonProperty("InformationReceived")
    @CCD(
        label = "Has the requested information been received?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo informationReceived;

    @JsonProperty("NoInformationAction")
    @CCD(
        label = "What should happen next?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsNoInformationAction",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsNoInformationAction noInformationAction;

    @JsonProperty("JurisdictionDecision")
    @CCD(
        label = "Jurisdiction decision",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsJurisdictionDecision",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsJurisdictionDecision jurisdictionDecision;

    @JsonProperty("JurisdictionReason")
    @CCD(
        label = "Reasons",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String jurisdictionReason;
}
