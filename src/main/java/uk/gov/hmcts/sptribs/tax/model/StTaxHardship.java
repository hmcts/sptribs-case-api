package uk.gov.hmcts.sptribs.tax.model;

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

/**
 * Hardship applications to HMRC, for indirect tax.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxHardship {

    @JsonProperty("AppliedToHmrc")
    @CCD(
        label = "Has the appellant applied to HMRC for hardship?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo appliedToHmrc;

    @JsonProperty("Outcome")
    @CCD(
        label = "Outcome of the hardship application",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxHardshipOutcome outcome;
}
