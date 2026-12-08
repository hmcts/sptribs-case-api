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
 * A stay of the case (a GLiMR clock stop).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxStay {

    @JsonProperty("Reason")
    @CCD(
        label = "Reason for the stay",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxStayReason",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxStayReason reason;

    @JsonProperty("LeadCaseReference")
    @CCD(
        label = "Lead case reference",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String leadCaseReference;

    @JsonProperty("ReviewDate")
    @CCD(
        label = "Review date",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate reviewDate;

    @JsonProperty("PreviousState")
    @CCD(
        label = "State before the stay",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String previousState;

    @JsonProperty("LiftNotes")
    @CCD(
        label = "Notes on lifting the stay",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String liftNotes;
}
