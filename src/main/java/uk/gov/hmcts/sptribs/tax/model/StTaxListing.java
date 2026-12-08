package uk.gov.hmcts.sptribs.tax.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import java.time.LocalDate;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.FixedRadioList;

/**
 * The listed hearing.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxListing {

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

    @JsonProperty("HearingType")
    @CCD(
        label = "Hearing type",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxListedHearingType",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxListedHearingType hearingType;

    @JsonProperty("TimeEstimate")
    @CCD(
        label = "Time estimate",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String timeEstimate;
}
