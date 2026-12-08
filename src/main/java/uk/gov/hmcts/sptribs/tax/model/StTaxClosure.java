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
 * Why and when the case was closed.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxClosure {

    @JsonProperty("DisposalType")
    @CCD(
        label = "Disposal",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxDisposal disposalType;

    @JsonProperty("WithdrawOrSettle")
    @CCD(
        label = "Withdrawn or settled?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxWithdrawalType",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxWithdrawalType withdrawOrSettle;

    @JsonProperty("Details")
    @CCD(
        label = "Details",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String details;

    @JsonProperty("ClosedDate")
    @CCD(
        label = "Date closed",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate closedDate;
}
