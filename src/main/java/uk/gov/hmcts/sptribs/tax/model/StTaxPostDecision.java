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
import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * An application to set aside a decision, or for permission to appeal.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxPostDecision {

    @JsonProperty("Kind")
    @CCD(
        label = "What is applied for?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxPostDecisionKind",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxPostDecisionKind kind;

    @JsonProperty("ReceivedDate")
    @CCD(
        label = "Date the application was received",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate receivedDate;

    @JsonProperty("InTime")
    @CCD(
        label = "Was the application made in time?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo inTime;

    @JsonProperty("Outcome")
    @CCD(
        label = "Outcome",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxPostDecisionOutcome",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxPostDecisionOutcome outcome;

    @JsonProperty("Reasons")
    @CCD(
        label = "Reasons for refusing",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String reasons;
}
