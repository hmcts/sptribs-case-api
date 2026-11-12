package uk.gov.hmcts.sptribs.nonrents.tab;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.CASEWORKER;

/**
 * Tabs for the Non-Rents case type, one per stage of the progression after the application
 * itself.
 *
 * <p>Property and site sections apply to different application types, so their tabs and
 * fields are conditioned on {@code appSubjectShape} — derived from the application type when
 * the case is created, and shown on the summary tab so the conditions can be evaluated.
 *
 * <p>Fields are addressed by CCD field id rather than by getter: they live on
 * {@code @JsonUnwrapped} complexes, so the id is {@code <prefix><JsonProperty>} and there is
 * no single getter to reference.
 */
@Component
public class StNonRentsCaseTypeTab implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    private static final String PROPERTY = "appSubjectShape=\"PROPERTY\"";
    private static final String SITE = "appSubjectShape=\"SITE\"";

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        buildSummaryTab(configBuilder);
        buildPartiesTab(configBuilder);
        buildPropertyTab(configBuilder);
        buildSiteTab(configBuilder);
        buildApplicationDetailsTab(configBuilder);
        buildFeesTab(configBuilder);
        buildVettingTab(configBuilder);
        buildDirectionsAndResponsesTab(configBuilder);
        buildHearingTab(configBuilder);
        buildDecisionAndPtaTab(configBuilder);
        buildClosureTab(configBuilder);
    }

    private void buildSummaryTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("summary", "Summary")
            .forRoles(CASEWORKER)
            .field("appApplicationType")
            .field("appSubjectShape")
            .field("appChannel")
            .field("appReceivedDate")
            .field("appCountyCourtClaimNumber", "appChannel=\"COUNTY_COURT_TRANSFER\"")
            .field("appDuplicateCheckDone");
    }

    private void buildPartiesTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("parties", "Parties")
            .forRoles(CASEWORKER)
            .field("Parties");
    }

    private void buildPropertyTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("property", "Property")
            .forRoles(CASEWORKER)
            .showCondition(PROPERTY)
            .field("propAddress")
            .field("propDescription");
    }

    private void buildSiteTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("site", "Site")
            .forRoles(CASEWORKER)
            .showCondition(SITE)
            .field("siteSiteName")
            .field("siteSiteAddress")
            .field("sitePitchAddress");
    }

    private void buildApplicationDetailsTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("applicationDetails", "Application details")
            .forRoles(CASEWORKER)
            .field("scRelatesToBsaSchedule8", PROPERTY)
            .field("scYears", PROPERTY)
            .field("pfrAgreementDate", SITE)
            .field("pfrReviewDate", SITE)
            .field("pfrDateOfLastReview", SITE)
            .field("pfrNoticeServedDate", SITE)
            .field("pfrProposedPitchFee", SITE)
            .field("hpPaperDeterminationRequested")
            .field("hpUnavailableDates")
            .field("hpAdjustments");
    }

    private void buildFeesTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("fees", "Fees")
            .forRoles(CASEWORKER)
            .field("feeApplicationFeeAmount")
            .field("feeApplicationFeeStatus")
            .field("feeHelpWithFeesReference", "feeApplicationFeeStatus=\"HELP_WITH_FEES\"")
            .field("feeNoticeToPayDate")
            .field("feeHearingFeeAmount")
            .field("feeHearingFeeStatus")
            .field("feeHearingFeeAction")
            .field("feeHearingFeeRequestedDate")
            .field("feeHearingFeeReminderDate");
    }

    private void buildVettingTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("vetting", "Vetting")
            .forRoles(CASEWORKER)
            .field("vetCompletenessOutcome")
            .field("vetInformationRequested")
            .field("vetInformationDueDate")
            .field("vetInformationReceived")
            .field("vetNoInformationAction")
            .field("vetJurisdictionDecision")
            .field("vetJurisdictionReason");
    }

    private void buildDirectionsAndResponsesTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("directionsAndResponses", "Directions and responses")
            .forRoles(CASEWORKER)
            .field("refReason")
            .field("refReferredFromState")
            .field("dirDeterminationRoute")
            .field("dirCaseManagementHearingHeld")
            .field("dirCmhNotes")
            .field("dirMediationSuitable")
            .field("dirMediationOutcome")
            .field("dirProvisionalHearingDate")
            .field("dirListingWindow")
            .field("dirResponsesDueDate")
            .field("dirDirectionsText")
            .field("respOutcome")
            .field("respCaseContinues")
            .field("respNotes");
    }

    private void buildHearingTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("hearing", "Hearing")
            .forRoles(CASEWORKER)
            .field("hrgHearingDate")
            .field("hrgVenue")
            .field("hrgPanel")
            .field("hrgRoomBooked")
            .field("hrgHearingType")
            .field("hrgHeldDate");
    }

    private void buildDecisionAndPtaTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("decisionAndPta", "Decision and PTA")
            .forRoles(CASEWORKER)
            .field("decOutcome")
            .field("decDecisionDate")
            .field("decSummary")
            .field("decUpdatedDecisionDate")
            .field("decUpdatedDecisionSummary")
            .field("ptaRequestedDate")
            .field("ptaRequestedBy")
            .field("ptaDecisionReviewed")
            .field("ptaGranted")
            .field("ptaNotes");
    }

    private void buildClosureTab(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.tab("closure", "Closure")
            .forRoles(CASEWORKER)
            .field("closeReason")
            .field("closeDetails")
            .field("closeClosedDate");
    }
}
