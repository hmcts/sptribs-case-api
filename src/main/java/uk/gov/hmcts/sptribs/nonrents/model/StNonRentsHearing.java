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

/**
 * The listing and the hearing itself.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsHearing {

    @JsonProperty("HearingDate")
    @CCD(
        label = "Hearing date",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate hearingDate;

    @JsonProperty("Venue")
    @CCD(
        label = "Venue",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String venue;

    @JsonProperty("Panel")
    @CCD(
        label = "Panel",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String panel;

    @JsonProperty("RoomBooked")
    @CCD(
        label = "Has a room been booked?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo roomBooked;

    @JsonProperty("HearingType")
    @CCD(
        label = "How was the application heard?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StNonRentsHearingType",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsHearingType hearingType;

    @JsonProperty("HeldDate")
    @CCD(
        label = "Date heard",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate heldDate;
}
