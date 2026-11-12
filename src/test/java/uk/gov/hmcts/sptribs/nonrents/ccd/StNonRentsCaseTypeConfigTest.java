package uk.gov.hmcts.sptribs.nonrents.ccd;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.CcdCaseType;
import uk.gov.hmcts.sptribs.common.ccd.CcdJurisdiction;
import uk.gov.hmcts.sptribs.common.ccd.CcdServiceCode;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsCloseCase;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsCompletenessCheck;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsCreateCase;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsDecideJurisdiction;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsDecidePta;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsGiveDirections;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsIssueDecision;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsIssueHearingNotice;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsListCase;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsRecordApplicationFee;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsRecordFurtherInfo;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsRecordHearing;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsRecordHearingFee;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsRecordMediation;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsRecordResponses;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsReferToJudge;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsRequestPta;
import uk.gov.hmcts.sptribs.nonrents.event.StNonRentsValidateApplication;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.SUPER_USER;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsTestUtil.configBuilder;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingFee;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingResponses;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Submitted;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Vetting;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.getEventsFrom;

class StNonRentsCaseTypeConfigTest {

    /** CCD's limit on an event name; the definition import rejects anything longer. */
    private static final int CCD_EVENT_NAME_LIMIT = 30;

    private static final List<CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole>> EVENTS = List.of(
        new StNonRentsCreateCase(),
        new StNonRentsValidateApplication(),
        new StNonRentsRecordApplicationFee(),
        new StNonRentsCompletenessCheck(),
        new StNonRentsRecordFurtherInfo(),
        new StNonRentsDecideJurisdiction(),
        new StNonRentsGiveDirections(),
        new StNonRentsListCase(),
        new StNonRentsRecordMediation(),
        new StNonRentsRecordResponses(),
        new StNonRentsIssueHearingNotice(),
        new StNonRentsRecordHearingFee(),
        new StNonRentsRecordHearing(),
        new StNonRentsIssueDecision(),
        new StNonRentsRequestPta(),
        new StNonRentsDecidePta(),
        new StNonRentsReferToJudge(),
        new StNonRentsCloseCase());

    @Test
    void shouldRegisterTheCaseTypeFromTheServiceCode() {
        final ConfigBuilderImpl<StNonRentsCaseData, StNonRentsState, UserRole> builder = configBuilder();

        new StNonRentsCaseTypeConfig().configure(builder);

        assertThat(CcdServiceCode.ST_NON_RENTS.getCaseType()).isEqualTo(CcdCaseType.NON_RENTS);
        assertThat(CcdCaseType.NON_RENTS.getCaseTypeName()).isEqualTo("StNonRents");
        assertThat(CcdServiceCode.ST_NON_RENTS.getJurisdiction())
            .isEqualTo(CcdJurisdiction.CRIMINAL_INJURIES_COMPENSATION);
    }

    @Test
    void shouldDeclareTheWholeProgression() {
        assertThat(events().keySet()).containsExactlyInAnyOrder(
            "create-case",
            "validate-application",
            "record-application-fee",
            "completeness-check",
            "record-further-info",
            "jurisdiction-decision",
            "give-directions",
            "list-case",
            "record-mediation",
            "record-responses",
            "issue-hearing-notice",
            "record-hearing-fee",
            "record-hearing",
            "issue-decision",
            "request-pta",
            "decide-pta",
            "refer-to-judge",
            "close-case");
    }

    @Test
    void shouldKeepEveryEventNameWithinCcdsLimit() {
        assertThat(events().values())
            .allSatisfy(event -> assertThat(event.getName().length())
                .describedAs("event '%s' name '%s'", event.getId(), event.getName())
                .isLessThanOrEqualTo(CCD_EVENT_NAME_LIMIT));
    }

    @Test
    void shouldGrantEveryEventToTheSuperUser() {
        assertThat(events().values())
            .allSatisfy(event -> assertThat(event.getGrants().keySet())
                .describedAs("event '%s'", event.getId())
                .contains(SUPER_USER));
    }

    @Test
    void shouldGrantEachEventToTheRoleThatOwnsTheStep() {
        final Map<String, Event<StNonRentsCaseData, UserRole, StNonRentsState>> events = events();

        assertThat(events.get("create-case").getGrants().keySet())
            .contains(ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_CASEWORKER);
        assertThat(events.get("jurisdiction-decision").getGrants().get(ST_CIC_SENIOR_CASEWORKER))
            .describedAs("the legal officer decides jurisdiction")
            .hasSize(3);
        assertThat(events.get("give-directions").getGrants().get(ST_CIC_JUDGE)).hasSize(3);
        assertThat(events.get("give-directions").getGrants().get(ST_CIC_HEARING_CENTRE_ADMIN))
            .describedAs("other actors can read the event in the history but not run it")
            .hasSize(1);
        assertThat(events.get("close-case").getGrants().keySet())
            .contains(ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_SENIOR_CASEWORKER, ST_CIC_JUDGE);
    }

    @Test
    void shouldDeclareWhereEachBranchingEventCanGo() {
        final Map<String, Event<StNonRentsCaseData, UserRole, StNonRentsState>> events = events();

        assertThat(events.get("create-case").getPreState()).isEmpty();
        assertThat(events.get("create-case").getPostState()).containsExactly(Submitted);
        assertThat(events.get("validate-application").getPreState()).containsExactly(Submitted);
        assertThat(events.get("validate-application").getPostState()).containsExactlyInAnyOrder(AwaitingFee, Vetting);
        assertThat(events.get("give-directions").getPreState()).containsExactly(AwaitingDirections);
        assertThat(events.get("give-directions").getPostState())
            .containsExactlyInAnyOrder(AwaitingResponses, CasePreparation);
        assertThat(events.get("refer-to-judge").getPreState()).doesNotContain(AwaitingDirections, Closed);
        assertThat(events.get("refer-to-judge").getPostState()).containsExactly(AwaitingDirections);
        assertThat(events.get("close-case").getPreState())
            .hasSize(StNonRentsState.values().length - 1)
            .doesNotContain(Closed);
    }

    @Test
    void shouldOnlyOfferEventsWhereThePreconditionHolds() {
        final Map<String, Event<StNonRentsCaseData, UserRole, StNonRentsState>> events = events();

        assertThat(events.get("jurisdiction-decision").getShowCondition())
            .isEqualTo("vetCompletenessOutcome=\"COMPLETE\"");
        assertThat(events.get("record-mediation").getShowCondition())
            .isEqualTo("dirMediationSuitable=\"Yes\"");
    }

    private Map<String, Event<StNonRentsCaseData, UserRole, StNonRentsState>> events() {
        final ConfigBuilderImpl<StNonRentsCaseData, StNonRentsState, UserRole> builder = configBuilder();
        EVENTS.forEach(event -> event.configure(builder));
        return getEventsFrom(builder);
    }
}
