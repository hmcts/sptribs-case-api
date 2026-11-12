package uk.gov.hmcts.sptribs.nonrents.model;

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

import static uk.gov.hmcts.ccd.sdk.type.FieldType.MoneyGBP;

/**
 * PH9 and PH13 — the pitch fee review the application challenges.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsPitchFeeReview {

    @JsonProperty("AgreementDate")
    @CCD(
        label = "Date of the pitch agreement",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate agreementDate;

    @JsonProperty("ReviewDate")
    @CCD(
        label = "Review date",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reviewDate;

    @JsonProperty("DateOfLastReview")
    @CCD(
        label = "Date of the last review",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate dateOfLastReview;

    @JsonProperty("NoticeServedDate")
    @CCD(
        label = "Date the pitch fee review notice was served",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate noticeServedDate;

    @JsonProperty("ProposedPitchFee")
    @CCD(
        label = "Proposed pitch fee",
        typeOverride = MoneyGBP,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String proposedPitchFee;
}
