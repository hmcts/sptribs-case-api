package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.AddressUK;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxAppeal;
import uk.gov.hmcts.sptribs.tax.model.StTaxAppellant;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseKind;
import uk.gov.hmcts.sptribs.tax.model.StTaxDecisionAppealed;
import uk.gov.hmcts.sptribs.tax.model.StTaxHardship;
import uk.gov.hmcts.sptribs.tax.model.StTaxHearingPreference;
import uk.gov.hmcts.sptribs.tax.model.StTaxRepresentative;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTimeLimits;

import java.util.ArrayList;
import java.util.List;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.unchanged;

/**
 * {@code create-case} — a caseworker keys in a new appeal or application, which arrives in
 * {@code Received}.
 *
 * <p>An appeal is against a decision, so the decision page applies only to appeals. An
 * application has no decision and says what it is instead. Hardship applies to indirect tax.
 * The decision date is checked on submit rather than marked mandatory, so the rule sits with
 * the other cross-field checks.
 */
@Component
public class StTaxCreateCase implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    static final String IS_APPEAL = "appCaseKind=\"APPEAL\"";
    static final String IS_APPLICATION = "appCaseKind=\"APPLICATION\"";
    static final String IS_INDIRECT = "appTaxType=\"INDIRECT\"";

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("create-case")
            .initialState(StTaxState.Received)
            .name("Create appeal or application")
            .description("Record a new Tax Chamber appeal or application")
            .showSummary()
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("appealPage")
                .pageLabel("Appeal or application")
                .complex(StTaxCaseData::getAppeal)
                    .mandatory(StTaxAppeal::getCaseKind)
                    .mandatory(StTaxAppeal::getApplicationType, IS_APPLICATION)
                    .mandatory(StTaxAppeal::getRespondent)
                    .mandatory(StTaxAppeal::getTaxType)
                    .mandatory(StTaxAppeal::getAppealSubject, IS_APPEAL)
                    .mandatory(StTaxAppeal::getAmountInDispute, IS_APPEAL)
                    .mandatory(StTaxAppeal::getGrounds)
                    .optional(StTaxAppeal::getRelatedAppealReference, IS_APPLICATION)
                    .done()
            .page("appellantPage")
                .pageLabel("Appellant")
                .complex(StTaxCaseData::getAppellant)
                    .mandatory(StTaxAppellant::getName)
                    .optional(StTaxAppellant::getCompany)
                    .complex(StTaxAppellant::getAddress)
                        .mandatory(AddressUK::getAddressLine1)
                        .optional(AddressUK::getAddressLine2)
                        .optional(AddressUK::getAddressLine3)
                        .optional(AddressUK::getPostTown)
                        .optional(AddressUK::getCounty)
                        .mandatory(AddressUK::getPostCode)
                        .optional(AddressUK::getCountry)
                        .done()
                    .optional(StTaxAppellant::getEmail)
                    .optional(StTaxAppellant::getPhone)
                    .optional(StTaxAppellant::getTaxReference)
                    .done()
            .page("representativePage")
                .pageLabel("Representative")
                .complex(StTaxCaseData::getRepresentative)
                    .optional(StTaxRepresentative::getName)
                    .optional(StTaxRepresentative::getOrganisation)
                    .optional(StTaxRepresentative::getEmail)
                    .optional(StTaxRepresentative::getAuthorised)
                    .done()
            .page("decisionAppealedPage")
                .pageLabel("Decision appealed")
                .showCondition(IS_APPEAL)
                .complex(StTaxCaseData::getDecisionAppealed)
                    .optional(StTaxDecisionAppealed::getDecisionDate)
                    .optional(StTaxDecisionAppealed::getDecisionReference)
                    .optional(StTaxDecisionAppealed::getReviewConcludedDate, "appTaxType=\"DIRECT\"")
                    .done()
            .page("timeLimitsPage")
                .pageLabel("Time limits")
                .complex(StTaxCaseData::getTimeLimits)
                    .mandatory(StTaxTimeLimits::getDateLodged)
                    .mandatory(StTaxTimeLimits::getLate)
                    .optional(StTaxTimeLimits::getLateReasons, "tlLate=\"Yes\"")
                    .done()
            .page("hardshipPage")
                .pageLabel("Hardship")
                .showCondition(IS_INDIRECT)
                .complex(StTaxCaseData::getHardship)
                    .mandatory(StTaxHardship::getAppliedToHmrc)
                    .optional(StTaxHardship::getOutcome, "hsAppliedToHmrc=\"Yes\"")
                    .done()
            .page("hearingPreferencePage")
                .pageLabel("Hearing preference")
                .complex(StTaxCaseData::getHearingPreference)
                    .mandatory(StTaxHearingPreference::getPreference)
                    .mandatory(StTaxHearingPreference::getAskedForHearing)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        final List<String> errors = new ArrayList<>();

        if (data.getAppeal().getCaseKind() == StTaxCaseKind.APPEAL
            && data.getDecisionAppealed().getDecisionDate() == null) {
            errors.add("Give the date of the decision being appealed");
        }
        final StTaxRepresentative representative = data.getRepresentative();
        if (hasText(representative.getName()) && representative.getAuthorised() == null) {
            errors.add("Say whether the representative is authorised to act for the appellant");
        }
        if (representative.getAuthorised() != null && !hasText(representative.getName())) {
            errors.add("Give the name of the representative");
        }

        return errors.isEmpty() ? unchanged(data) : reject(data, errors);
    }

    private static boolean hasText(final String value) {
        return value != null && !value.isBlank();
    }
}
