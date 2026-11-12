package uk.gov.hmcts.sptribs.nonrents.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonUnwrapped;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.ccd.sdk.api.CCD;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.sptribs.ciccase.model.access.CaseworkerWithCAAAccess;
import uk.gov.hmcts.sptribs.ciccase.model.access.DefaultAccess;

import java.util.List;

/**
 * Case data for the Non-Rents case type — a Property Chamber (Residential Property) application
 * that is not about a rent: service charges, pitch fees and the rest.
 *
 * <p>This class IS the case type. {@code CCDDefinitionGenerator} groups configs by their
 * case-data class and writes one definition directory per group, so every config for this
 * case type is typed on this class and nothing else can reach it. See
 * {@code docs/adding-a-case-type.md}.
 *
 * <p>One case type serves every non-rent application type. The type is data
 * ({@link StNonRentsApplication#getApplicationType()}); the sections specific to one kind of
 * application are present on every case and shown only where they apply.
 *
 * <p>One {@code @JsonUnwrapped} complex per section, so a field's CCD id is
 * {@code <prefix><JsonProperty>}. CCD caps field ids at 70 characters and the ids are built
 * from the prefix, not truncated; {@code StNonRentsCaseDataTest} asserts the budget holds.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StNonRentsCaseData {

    @JsonUnwrapped(prefix = "app")
    @Builder.Default
    @CCD(
        label = "Application",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsApplication application = new StNonRentsApplication();

    @JsonProperty("Parties")
    @CCD(
        label = "Parties",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private List<ListValue<StNonRentsParty>> parties;

    @JsonUnwrapped(prefix = "prop")
    @Builder.Default
    @CCD(
        label = "Property",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsSubjectProperty property = new StNonRentsSubjectProperty();

    @JsonUnwrapped(prefix = "site")
    @Builder.Default
    @CCD(
        label = "Site and pitch",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsSite site = new StNonRentsSite();

    @JsonUnwrapped(prefix = "sc")
    @Builder.Default
    @CCD(
        label = "Service charges",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsServiceCharges serviceCharges = new StNonRentsServiceCharges();

    @JsonUnwrapped(prefix = "pfr")
    @Builder.Default
    @CCD(
        label = "Pitch fee review",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsPitchFeeReview pitchFeeReview = new StNonRentsPitchFeeReview();

    @JsonUnwrapped(prefix = "hp")
    @Builder.Default
    @CCD(
        label = "Hearing preference",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsHearingPreference hearingPreference = new StNonRentsHearingPreference();

    @JsonUnwrapped(prefix = "fee")
    @Builder.Default
    @CCD(
        label = "Fees",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsFees fees = new StNonRentsFees();

    @JsonUnwrapped(prefix = "vet")
    @Builder.Default
    @CCD(
        label = "Vetting",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsVetting vetting = new StNonRentsVetting();

    @JsonUnwrapped(prefix = "dir")
    @Builder.Default
    @CCD(
        label = "Directions",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsDirections directions = new StNonRentsDirections();

    @JsonUnwrapped(prefix = "resp")
    @Builder.Default
    @CCD(
        label = "Responses",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsResponses responses = new StNonRentsResponses();

    @JsonUnwrapped(prefix = "hrg")
    @Builder.Default
    @CCD(
        label = "Hearing",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsHearing hearing = new StNonRentsHearing();

    @JsonUnwrapped(prefix = "dec")
    @Builder.Default
    @CCD(
        label = "Decision",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsDecision decision = new StNonRentsDecision();

    @JsonUnwrapped(prefix = "pta")
    @Builder.Default
    @CCD(
        label = "Permission to appeal",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsPermissionToAppeal permissionToAppeal = new StNonRentsPermissionToAppeal();

    @JsonUnwrapped(prefix = "ref")
    @Builder.Default
    @CCD(
        label = "Referral to a judge",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsReferral referral = new StNonRentsReferral();

    @JsonUnwrapped(prefix = "close")
    @Builder.Default
    @CCD(
        label = "Closure",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StNonRentsClosure closure = new StNonRentsClosure();
}
