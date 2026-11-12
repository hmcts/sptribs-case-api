package uk.gov.hmcts.sptribs.nonrents.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import static uk.gov.hmcts.ccd.sdk.type.FieldType.TextArea;

/**
 * The most recent referral to a judge, and where the case was referred from.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsReferral {

    @JsonProperty("Reason")
    @CCD(
        label = "Reason for referral",
        typeOverride = TextArea,
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String reason;

    @JsonProperty("ReferredFromState")
    @CCD(
        label = "Referred from",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String referredFromState;
}
