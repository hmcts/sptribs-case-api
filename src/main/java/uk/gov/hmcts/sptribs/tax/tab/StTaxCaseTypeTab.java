package uk.gov.hmcts.sptribs.tax.tab;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.CASEWORKER;

/**
 * Tabs for the Tax case type, one per stage of the progression.
 *
 * <p>Fields are addressed by CCD field id rather than by getter: they live on
 * {@code @JsonUnwrapped} complexes, so the id is {@code <prefix><JsonProperty>} and there is
 * no single getter to reference.
 */
@Component
public class StTaxCaseTypeTab implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    private static final String APPEAL = "appCaseKind=\"APPEAL\"";
    private static final String APPLICATION = "appCaseKind=\"APPLICATION\"";
    private static final String INDIRECT = "appTaxType=\"INDIRECT\"";

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        buildSummaryTab(configBuilder);
        buildAppealTab(configBuilder);
        buildPartiesTab(configBuilder);
        buildPreAcceptanceTab(configBuilder);
        buildProgressionTab(configBuilder);
        buildHearingTab(configBuilder);
        buildDecisionTab(configBuilder);
        buildStayTab(configBuilder);
        buildNotesTab(configBuilder);
        buildClosureTab(configBuilder);
    }

    private void buildSummaryTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("summary", "Summary")
            .forRoles(CASEWORKER)
            .field("appCaseKind")
            .field("appApplicationType", APPLICATION)
            .field("appRespondent")
            .field("appTaxType")
            .field("catTrack")
            .field("catSocDueDate")
            .field("catHmrcBundleDueDate")
            .field("lstHearingDate");
    }

    private void buildAppealTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("appeal", "Appeal")
            .forRoles(CASEWORKER)
            .field("appAppealSubject", APPEAL)
            .field("appAmountInDispute", APPEAL)
            .field("appGrounds")
            .field("appRelatedAppealReference", APPLICATION)
            .field("dapDecisionDate", APPEAL)
            .field("dapDecisionReference", APPEAL)
            .field("dapReviewConcludedDate", APPEAL)
            .field("tlDateLodged")
            .field("tlLate")
            .field("tlLateReasons", "tlLate=\"Yes\"")
            .field("hsAppliedToHmrc", INDIRECT)
            .field("hsOutcome", INDIRECT)
            .field("hpPreference")
            .field("hpAskedForHearing")
            .field("hpRequestedDate");
    }

    private void buildPartiesTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("parties", "Parties")
            .forRoles(CASEWORKER)
            .field("aplName")
            .field("aplCompany")
            .field("aplAddress")
            .field("aplEmail")
            .field("aplPhone")
            .field("aplTaxReference")
            .field("repName")
            .field("repOrganisation")
            .field("repEmail")
            .field("repAuthorised");
    }

    private void buildPreAcceptanceTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("preAcceptance", "Pre-acceptance")
            .forRoles(CASEWORKER)
            .field("preDecisionAttached")
            .field("preRepProperlyAppointed")
            .field("preInTime")
            .field("preLateReasonsProvided")
            .field("preHardshipDealtWith")
            .field("preOutcome")
            .field("preMissingInformation")
            .field("retOutcome")
            .field("retInformationReceivedDate")
            .field("retNotes");
    }

    private void buildProgressionTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("progression", "Progression")
            .forRoles(CASEWORKER)
            .field("catTrack")
            .field("catTrackChangeReason")
            .field("catAcknowledgementDate")
            .field("catSocDueDate")
            .field("socReceivedDate")
            .field("socSaysMiscategorised")
            .field("socSuggestedTrack", "socSaysMiscategorised=\"Yes\"")
            .field("dirLevel")
            .field("dirText")
            .field("dirTimeEstimate");
    }

    private void buildHearingTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("hearing", "Hearing")
            .forRoles(CASEWORKER)
            .field("lstHearingDate")
            .field("lstVenue")
            .field("lstHearingType")
            .field("lstTimeEstimate")
            .field("catHmrcBundleDueDate")
            .field("hrgOutcome")
            .field("hrgNotes");
    }

    private void buildDecisionTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("decision", "Decision")
            .forRoles(CASEWORKER)
            .field("decOutcome")
            .field("decDecisionDate")
            .field("decSummary")
            .field("decIssuedDate")
            .field("postKind")
            .field("postReceivedDate")
            .field("postInTime")
            .field("postOutcome")
            .field("postReasons", "postOutcome=\"REFUSED\"");
    }

    private void buildStayTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("stay", "Stay")
            .forRoles(CASEWORKER)
            .field("stayReason")
            .field("stayLeadCaseReference", "stayReason=\"LEAD_CASE_RULE_18\"")
            .field("stayReviewDate")
            .field("stayPreviousState")
            .field("stayLiftNotes");
    }

    private void buildNotesTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("notes", "Notes")
            .forRoles(CASEWORKER)
            .field("Notes");
    }

    private void buildClosureTab(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.tab("closure", "Closure")
            .forRoles(CASEWORKER)
            .field("closeDisposalType")
            .field("closeWithdrawOrSettle")
            .field("closeDetails")
            .field("closeClosedDate");
    }
}
