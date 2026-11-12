package uk.gov.hmcts.sptribs.nonrents.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplicationType;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsParty;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsPartyRole;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsPartyRole.APPLICANT;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsPartyRole.RESPONDENT;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Submitted;

class StNonRentsCreateCaseTest {

    private final StNonRentsCreateCase event = new StNonRentsCreateCase();

    @ParameterizedTest
    @EnumSource(StNonRentsApplicationType.class)
    void shouldDeriveTheSubjectAndFeesFromTheApplicationType(final StNonRentsApplicationType type) {
        final StNonRentsCaseData data = data(person(APPLICANT, "Ann", "Smith"));
        data.getApplication().setApplicationType(type);

        final var response = event.aboutToSubmit(caseIn(Submitted, data), caseIn(Submitted, data));

        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getData().getApplication().getSubjectShape()).isEqualTo(type.getSubjectShape());
        assertThat(response.getData().getFees().getApplicationFeeAmount())
            .isEqualTo(String.valueOf(type.getApplicationFeePence()));
        assertThat(response.getData().getFees().getHearingFeeAmount())
            .isEqualTo(String.valueOf(type.getHearingFeePence()));
    }

    @Test
    void shouldAcceptAnOrganisationIdentifiedOnlyByCompanyName() {
        final StNonRentsCaseData data = data(
            person(APPLICANT, "Ann", "Smith"),
            StNonRentsParty.builder().role(RESPONDENT).companyName("Parkside Estates Ltd").build());
        data.getApplication().setApplicationType(StNonRentsApplicationType.PH9);

        final var response = event.aboutToSubmit(caseIn(Submitted, data), caseIn(Submitted, data));

        assertThat(response.getErrors()).isNullOrEmpty();
    }

    @Test
    void shouldRequireAtLeastOneApplicant() {
        final StNonRentsCaseData data = data(person(RESPONDENT, "Bob", "Jones"));
        data.getApplication().setApplicationType(StNonRentsApplicationType.LEASEHOLD_3);

        final var response = event.aboutToSubmit(caseIn(Submitted, data), caseIn(Submitted, data));

        assertThat(response.getErrors()).containsExactly("Add at least one applicant");
        assertThat(response.getData().getApplication().getSubjectShape()).isNull();
    }

    @Test
    void shouldRequireAnApplicantWhenThereAreNoParties() {
        assertThat(StNonRentsCreateCase.partyErrors(null)).containsExactly("Add at least one applicant");
    }

    @Test
    void shouldRequireEveryPartyToHaveAFullNameOrACompanyName() {
        final StNonRentsCaseData data = data(
            person(APPLICANT, "Ann", "Smith"),
            person(RESPONDENT, "Bob", null));
        data.getApplication().setApplicationType(StNonRentsApplicationType.LEASEHOLD_3);

        final var response = event.aboutToSubmit(caseIn(Submitted, data), caseIn(Submitted, data));

        assertThat(response.getErrors()).containsExactly("Party 2: give a first and last name, or a company name");
    }

    private static StNonRentsParty person(final StNonRentsPartyRole role, final String first, final String last) {
        return StNonRentsParty.builder().role(role).firstName(first).lastName(last).build();
    }

    private static StNonRentsCaseData data(final StNonRentsParty... parties) {
        final List<ListValue<StNonRentsParty>> values = Arrays.stream(parties)
            .map(party -> ListValue.<StNonRentsParty>builder().value(party).build())
            .toList();
        return StNonRentsCaseData.builder().parties(values).build();
    }
}
