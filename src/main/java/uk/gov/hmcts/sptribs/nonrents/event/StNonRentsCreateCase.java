package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.AddressUK;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplication;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplicationType;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsHearingPreference;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsParty;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsPartyRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsPitchFeeReview;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsServiceCharges;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsSite;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsSubjectProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.unchanged;

/**
 * {@code create-case} — an administrator keys in a new application, which arrives in
 * {@code Submitted}.
 *
 * <p>The property and service charge pages apply to Leasehold 3, the site and pitch-fee pages
 * to PH9 and PH13. They key off the application type rather than the subject shape because the
 * shape is derived on submit and does not exist yet while the pages are being filled in.
 */
@Component
public class StNonRentsCreateCase implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    static final String PROPERTY_APPLICATION = "appApplicationType=\"LEASEHOLD_3\"";
    static final String SITE_APPLICATION = "appApplicationType=\"PH9\" OR appApplicationType=\"PH13\"";

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("create-case")
            .initialState(StNonRentsState.Submitted)
            .name("Create application")
            .description("Record a new Property Chamber non-rent application")
            .showSummary()
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("applicationPage")
                .pageLabel("Application")
                .complex(StNonRentsCaseData::getApplication)
                    .mandatory(StNonRentsApplication::getApplicationType)
                    .mandatory(StNonRentsApplication::getChannel)
                    .mandatory(StNonRentsApplication::getReceivedDate)
                    .optional(StNonRentsApplication::getCountyCourtClaimNumber, "appChannel=\"COUNTY_COURT_TRANSFER\"")
                    .done()
            .page("partiesPage")
                .pageLabel("Parties")
                .list(StNonRentsCaseData::getParties)
                    .mandatory(StNonRentsParty::getRole)
                    .mandatory(StNonRentsParty::getRoleLabel)
                    .optional(StNonRentsParty::getFirstName)
                    .optional(StNonRentsParty::getLastName)
                    .optional(StNonRentsParty::getCompanyName)
                    .complex(StNonRentsParty::getAddress)
                        .mandatory(AddressUK::getAddressLine1)
                        .optional(AddressUK::getAddressLine2)
                        .optional(AddressUK::getAddressLine3)
                        .optional(AddressUK::getPostTown)
                        .optional(AddressUK::getCounty)
                        .mandatory(AddressUK::getPostCode)
                        .optional(AddressUK::getCountry)
                        .done()
                    .optional(StNonRentsParty::getEmail)
                    .optional(StNonRentsParty::getPhone)
                    .optional(StNonRentsParty::getRepresentativeName)
                    .optional(StNonRentsParty::getRepresentativeEmail)
                    .done()
            .page("propertyPage")
                .pageLabel("Property")
                .showCondition(PROPERTY_APPLICATION)
                .complex(StNonRentsCaseData::getProperty)
                    .complex(StNonRentsSubjectProperty::getAddress)
                        .mandatory(AddressUK::getAddressLine1)
                        .optional(AddressUK::getAddressLine2)
                        .optional(AddressUK::getAddressLine3)
                        .optional(AddressUK::getPostTown)
                        .optional(AddressUK::getCounty)
                        .mandatory(AddressUK::getPostCode)
                        .optional(AddressUK::getCountry)
                        .done()
                    .optional(StNonRentsSubjectProperty::getDescription)
                    .done()
            .page("sitePage")
                .pageLabel("Site and pitch")
                .showCondition(SITE_APPLICATION)
                .complex(StNonRentsCaseData::getSite)
                    .mandatory(StNonRentsSite::getSiteName)
                    .complex(StNonRentsSite::getSiteAddress)
                        .mandatory(AddressUK::getAddressLine1)
                        .optional(AddressUK::getAddressLine2)
                        .optional(AddressUK::getAddressLine3)
                        .optional(AddressUK::getPostTown)
                        .optional(AddressUK::getCounty)
                        .mandatory(AddressUK::getPostCode)
                        .optional(AddressUK::getCountry)
                        .done()
                    .complex(StNonRentsSite::getPitchAddress)
                        .optional(AddressUK::getAddressLine1)
                        .optional(AddressUK::getAddressLine2)
                        .optional(AddressUK::getAddressLine3)
                        .optional(AddressUK::getPostTown)
                        .optional(AddressUK::getCounty)
                        .optional(AddressUK::getPostCode)
                        .optional(AddressUK::getCountry)
                        .done()
                    .done()
            .page("serviceChargesPage")
                .pageLabel("Service charges")
                .showCondition(PROPERTY_APPLICATION)
                .complex(StNonRentsCaseData::getServiceCharges)
                    .mandatory(StNonRentsServiceCharges::getRelatesToBsaSchedule8)
                    // Every member of a year is required, which is what a mandatory collection
                    // without overrides gives. list() cannot be used here: inside an unwrapped
                    // complex the SDK prefixes the id twice ("scScYears") and the import fails.
                    .mandatory(StNonRentsServiceCharges::getYears)
                    .done()
            .page("pitchFeeReviewPage")
                .pageLabel("Pitch fee review")
                .showCondition(SITE_APPLICATION)
                .complex(StNonRentsCaseData::getPitchFeeReview)
                    .optional(StNonRentsPitchFeeReview::getAgreementDate)
                    .mandatory(StNonRentsPitchFeeReview::getReviewDate)
                    .optional(StNonRentsPitchFeeReview::getDateOfLastReview)
                    .mandatory(StNonRentsPitchFeeReview::getNoticeServedDate)
                    .mandatory(StNonRentsPitchFeeReview::getProposedPitchFee)
                    .done()
            .page("hearingPreferencePage")
                .pageLabel("Hearing preference")
                .complex(StNonRentsCaseData::getHearingPreference)
                    .mandatory(StNonRentsHearingPreference::getPaperDeterminationRequested)
                    .optional(StNonRentsHearingPreference::getUnavailableDates)
                    .optional(StNonRentsHearingPreference::getAdjustments)
                    .done()
            .done();
    }

    /** Derives everything that follows from the application type, so no one keys it twice. */
    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        final List<String> errors = partyErrors(data.getParties());
        if (!errors.isEmpty()) {
            return AboutToStartOrSubmitResponse.<StNonRentsCaseData, StNonRentsState>builder()
                .data(data)
                .errors(errors)
                .build();
        }

        final StNonRentsApplicationType type = data.getApplication().getApplicationType();
        data.getApplication().setSubjectShape(type.getSubjectShape());
        data.getFees().setApplicationFeeAmount(String.valueOf(type.getApplicationFeePence()));
        data.getFees().setHearingFeeAmount(String.valueOf(type.getHearingFeePence()));
        return unchanged(data);
    }

    /**
     * Names are optional per party because an organisation has only a company name, so the
     * rule that every party is identifiable can only be checked here.
     */
    static List<String> partyErrors(final List<ListValue<StNonRentsParty>> parties) {
        final List<String> errors = new ArrayList<>();
        final List<StNonRentsParty> values = parties == null
            ? List.of()
            : parties.stream().map(ListValue::getValue).filter(Objects::nonNull).toList();

        if (values.stream().noneMatch(party -> party.getRole() == StNonRentsPartyRole.APPLICANT)) {
            errors.add("Add at least one applicant");
        }
        for (int i = 0; i < values.size(); i++) {
            final StNonRentsParty party = values.get(i);
            final boolean named = hasText(party.getFirstName()) && hasText(party.getLastName());
            if (!named && !hasText(party.getCompanyName())) {
                errors.add("Party " + (i + 1) + ": give a first and last name, or a company name");
            }
        }
        return errors;
    }

    private static boolean hasText(final String value) {
        return value != null && !value.isBlank();
    }
}
