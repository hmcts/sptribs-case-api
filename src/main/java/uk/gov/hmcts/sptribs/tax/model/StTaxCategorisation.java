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
import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * Track, acknowledgement and the dates that follow from them.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxCategorisation {

    @JsonProperty("Track")
    @CCD(
        label = "Track",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxTrack",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxTrack track;

    @JsonProperty("TrackChangeReason")
    @CCD(
        label = "Reason for changing the track",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String trackChangeReason;

    @JsonProperty("AcknowledgementDate")
    @CCD(
        label = "Date the appeal was acknowledged",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate acknowledgementDate;

    @JsonProperty("SocDueDate")
    @CCD(
        label = "Statement of case due",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate socDueDate;

    @JsonProperty("HmrcBundleDueDate")
    @CCD(
        label = "HMRC bundle due",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate hmrcBundleDueDate;
}
