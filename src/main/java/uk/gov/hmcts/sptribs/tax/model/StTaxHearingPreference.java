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
 * How the appellant wants the case decided.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxHearingPreference {

    @JsonProperty("Preference")
    @CCD(
        label = "How does the appellant want the case decided?",
        typeOverride = FixedRadioList,
        typeParameterOverride = "StTaxHearingMode",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxHearingMode preference;

    @JsonProperty("AskedForHearing")
    @CCD(
        label = "Has the appellant asked for a hearing?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo askedForHearing;

    @JsonProperty("RequestedDate")
    @CCD(
        label = "Date the appellant asked for a hearing",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    @JsonFormat(pattern = "yyyy-MM-dd")
    private LocalDate requestedDate;
}
