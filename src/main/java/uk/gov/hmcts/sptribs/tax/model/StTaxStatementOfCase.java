package uk.gov.hmcts.sptribs.tax.model;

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
 * HMRC's statement of case.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxStatementOfCase {

    @JsonProperty("ReceivedDate")
    @CCD(
        label = "Date the statement of case was received",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate receivedDate;

    @JsonProperty("SaysMiscategorised")
    @CCD(
        label = "Does the statement of case say the case was miscategorised?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo saysMiscategorised;

    @JsonProperty("SuggestedTrack")
    @CCD(
        label = "Track the statement of case suggests",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxTrack",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxTrack suggestedTrack;
}
