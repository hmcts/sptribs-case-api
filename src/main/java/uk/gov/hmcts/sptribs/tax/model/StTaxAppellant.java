package uk.gov.hmcts.sptribs.tax.model;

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
 * The appellant.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxAppellant {

    @JsonProperty("Name")
    @CCD(
        label = "Appellant's name",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String name;

    @JsonProperty("Company")
    @CCD(
        label = "Company or organisation",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String company;

    @JsonProperty("Address")
    @CCD(
        label = "Address",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private AddressUK address;

    @JsonProperty("Email")
    @CCD(
        label = "Email address",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String email;

    @JsonProperty("Phone")
    @CCD(
        label = "Phone number",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String phone;

    @JsonProperty("TaxReference")
    @CCD(
        label = "Tax reference (UTR, VAT or NI number)",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String taxReference;
}
