package uk.gov.hmcts.sptribs.nonrents.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.AddressUK;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

/**
 * The park home site and pitch. Applies to pitch fee applications (PH9, PH13).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsSite {

    @JsonProperty("SiteName")
    @CCD(
        label = "Name of the site",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String siteName;

    @JsonProperty("SiteAddress")
    @CCD(
        label = "Address of the site",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private AddressUK siteAddress;

    @JsonProperty("PitchAddress")
    @CCD(
        label = "Address of the pitch",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private AddressUK pitchAddress;
}
