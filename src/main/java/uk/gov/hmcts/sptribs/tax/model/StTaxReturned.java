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
 * What happened to an appeal returned to the appellant.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxReturned {

    @JsonProperty("Outcome")
    @CCD(
        label = "What happened to the returned appeal?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxReturnOutcome",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxReturnOutcome outcome;

    @JsonProperty("InformationReceivedDate")
    @CCD(
        label = "Date the information was received",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate informationReceivedDate;

    @JsonProperty("Notes")
    @CCD(
        label = "Notes",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String notes;
}
