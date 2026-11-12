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
 * One party to the application.
 *
 * <p>Parties are a role-tagged collection rather than a field family per role: the roles that
 * exist, and what they are called, differ by application type — a site owner and an occupier
 * on a pitch fee application, a landlord and a leaseholder on a service charge one.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsParty {

    @JsonProperty("Role")
    @CCD(
        label = "Role",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsPartyRole role;

    @JsonProperty("RoleLabel")
    @CCD(
        label = "Role as described on the application",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String roleLabel;

    @JsonProperty("FirstName")
    @CCD(
        label = "First name",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String firstName;

    @JsonProperty("LastName")
    @CCD(
        label = "Last name",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String lastName;

    @JsonProperty("CompanyName")
    @CCD(
        label = "Company or organisation name",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String companyName;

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

    @JsonProperty("RepresentativeName")
    @CCD(
        label = "Representative's name",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String representativeName;

    @JsonProperty("RepresentativeEmail")
    @CCD(
        label = "Representative's email address",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private String representativeEmail;
}
