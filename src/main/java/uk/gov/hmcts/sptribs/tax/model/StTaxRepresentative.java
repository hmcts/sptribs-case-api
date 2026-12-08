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
 * The appellant's representative, if there is one.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxRepresentative {

    @JsonProperty("Name")
    @CCD(
        label = "Representative's name",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String name;

    @JsonProperty("Organisation")
    @CCD(
        label = "Representative's organisation",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String organisation;

    @JsonProperty("Email")
    @CCD(
        label = "Representative's email address",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String email;

    @JsonProperty("Authorised")
    @CCD(
        label = "Is the representative authorised to act for the appellant?",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private YesOrNo authorised;
}
