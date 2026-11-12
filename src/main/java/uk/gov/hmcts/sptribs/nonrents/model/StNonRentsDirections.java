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
 * The judge's directions: how the application will be determined and what the parties must do.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsDirections {

    @JsonProperty("DeterminationRoute")
    @CCD(
        label = "How will the application be determined?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsDeterminationRoute",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsDeterminationRoute determinationRoute;

    @JsonProperty("CaseManagementHearingHeld")
    @CCD(
        label = "Was a case management hearing held?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo caseManagementHearingHeld;

    @JsonProperty("CmhNotes")
    @CCD(
        label = "Case management hearing notes",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String cmhNotes;

    @JsonProperty("MediationSuitable")
    @CCD(
        label = "Is the case suitable for mediation?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo mediationSuitable;

    @JsonProperty("MediationOutcome")
    @CCD(
        label = "Mediation outcome",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsMediationOutcome",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsMediationOutcome mediationOutcome;

    @JsonProperty("ProvisionalHearingDate")
    @CCD(
        label = "Provisional hearing date",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate provisionalHearingDate;

    @JsonProperty("ListingWindow")
    @CCD(
        label = "Listing window",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String listingWindow;

    @JsonProperty("ResponsesDueDate")
    @CCD(
        label = "Responses due by",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate responsesDueDate;

    @JsonProperty("DirectionsText")
    @CCD(
        label = "Directions",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String directionsText;
}
