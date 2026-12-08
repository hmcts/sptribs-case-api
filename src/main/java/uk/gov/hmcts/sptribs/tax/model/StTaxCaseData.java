package uk.gov.hmcts.sptribs.tax.model;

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
 * Case data for the Tax case type: a First-tier Tribunal (Tax Chamber) appeal or application.
 *
 * <p>This class IS the case type. {@code CCDDefinitionGenerator} groups configs by their
 * case-data class and writes one definition directory per group, so every config for this
 * case type is typed on this class and nothing else can reach it. See
 * {@code docs/adding-a-case-type.md}.
 *
 * <p>One case type serves every kind of Tax case. Whether it is an appeal or an application,
 * the tax type and the track are data; the sections that apply to one branch are present on
 * every case and shown only where they apply.
 *
 * <p>One {@code @JsonUnwrapped} complex per section, so a field's CCD id is
 * {@code <prefix><JsonProperty>}. CCD caps field ids at 70 characters and the ids are built
 * from the prefix, not truncated; {@code StTaxCaseDataTest} asserts the budget holds.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
public class StTaxCaseData {

    @JsonUnwrapped(prefix = "app")
    @Builder.Default
    @CCD(
        label = "Appeal or application",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxAppeal appeal = new StTaxAppeal();

    @JsonUnwrapped(prefix = "apl")
    @Builder.Default
    @CCD(
        label = "Appellant",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxAppellant appellant = new StTaxAppellant();

    @JsonUnwrapped(prefix = "rep")
    @Builder.Default
    @CCD(
        label = "Representative",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxRepresentative representative = new StTaxRepresentative();

    @JsonUnwrapped(prefix = "dap")
    @Builder.Default
    @CCD(
        label = "Decision appealed",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxDecisionAppealed decisionAppealed = new StTaxDecisionAppealed();

    @JsonUnwrapped(prefix = "tl")
    @Builder.Default
    @CCD(
        label = "Time limits",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxTimeLimits timeLimits = new StTaxTimeLimits();

    @JsonUnwrapped(prefix = "hs")
    @Builder.Default
    @CCD(
        label = "Hardship",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxHardship hardship = new StTaxHardship();

    @JsonUnwrapped(prefix = "hp")
    @Builder.Default
    @CCD(
        label = "Hearing preference",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxHearingPreference hearingPreference = new StTaxHearingPreference();

    @JsonUnwrapped(prefix = "pre")
    @Builder.Default
    @CCD(
        label = "Pre-acceptance",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxPreAcceptance preAcceptance = new StTaxPreAcceptance();

    @JsonUnwrapped(prefix = "ret")
    @Builder.Default
    @CCD(
        label = "Returned appeal",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxReturned returned = new StTaxReturned();

    @JsonUnwrapped(prefix = "cat")
    @Builder.Default
    @CCD(
        label = "Categorisation",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxCategorisation categorisation = new StTaxCategorisation();

    @JsonUnwrapped(prefix = "soc")
    @Builder.Default
    @CCD(
        label = "Statement of case",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxStatementOfCase statementOfCase = new StTaxStatementOfCase();

    @JsonUnwrapped(prefix = "dir")
    @Builder.Default
    @CCD(
        label = "Directions",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxDirections directions = new StTaxDirections();

    @JsonUnwrapped(prefix = "lst")
    @Builder.Default
    @CCD(
        label = "Listing",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxListing listing = new StTaxListing();

    @JsonUnwrapped(prefix = "hrg")
    @Builder.Default
    @CCD(
        label = "Hearing",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxHearingRecord hearingRecord = new StTaxHearingRecord();

    @JsonUnwrapped(prefix = "dec")
    @Builder.Default
    @CCD(
        label = "Decision",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxDecision decision = new StTaxDecision();

    @JsonUnwrapped(prefix = "stay")
    @Builder.Default
    @CCD(
        label = "Stay",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxStay stay = new StTaxStay();

    @JsonUnwrapped(prefix = "post")
    @Builder.Default
    @CCD(
        label = "After the decision",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxPostDecision postDecision = new StTaxPostDecision();

    @JsonProperty("Notes")
    @CCD(
        label = "Notes",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private List<ListValue<StTaxNote>> notes;

    @JsonUnwrapped(prefix = "close")
    @Builder.Default
    @CCD(
        label = "Closure",
        access = {DefaultAccess.class, CaseworkerWithCAAAccess.class}
    )
    private StTaxClosure closure = new StTaxClosure();
}
