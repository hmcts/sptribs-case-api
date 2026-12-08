package uk.gov.hmcts.sptribs.tax.ccd;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.CcdCaseType;
import uk.gov.hmcts.sptribs.common.ccd.CcdJurisdiction;
import uk.gov.hmcts.sptribs.common.ccd.CcdServiceCode;
import uk.gov.hmcts.sptribs.tax.event.StTaxAddNote;
import uk.gov.hmcts.sptribs.tax.event.StTaxApplyAfterDecision;
import uk.gov.hmcts.sptribs.tax.event.StTaxCategoriseAndAcknowledge;
import uk.gov.hmcts.sptribs.tax.event.StTaxChangeTrack;
import uk.gov.hmcts.sptribs.tax.event.StTaxCloseCase;
import uk.gov.hmcts.sptribs.tax.event.StTaxCreateCase;
import uk.gov.hmcts.sptribs.tax.event.StTaxDecideApplicationAfterDecision;
import uk.gov.hmcts.sptribs.tax.event.StTaxIssueDecision;
import uk.gov.hmcts.sptribs.tax.event.StTaxIssueDirections;
import uk.gov.hmcts.sptribs.tax.event.StTaxLiftStay;
import uk.gov.hmcts.sptribs.tax.event.StTaxListHearing;
import uk.gov.hmcts.sptribs.tax.event.StTaxPreAcceptanceCheck;
import uk.gov.hmcts.sptribs.tax.event.StTaxRecordHearing;
import uk.gov.hmcts.sptribs.tax.event.StTaxRecordReturnedInformation;
import uk.gov.hmcts.sptribs.tax.event.StTaxRecordStatementOfCase;
import uk.gov.hmcts.sptribs.tax.event.StTaxRequestHearing;
import uk.gov.hmcts.sptribs.tax.event.StTaxStayCase;
import uk.gov.hmcts.sptribs.tax.event.StTaxWithdrawOrSettle;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.SUPER_USER;
import static uk.gov.hmcts.sptribs.tax.StTaxTestUtil.configBuilder;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Accepted;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingStatementOfCase;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Closed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Decided;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Listed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.PermissionToAppeal;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Received;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Returned;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Stayed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.WithRegistrar;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.getEventsFrom;

class StTaxCaseTypeConfigTest {

    /** CCD's limit on an event name; the definition import rejects anything longer. */
    private static final int CCD_EVENT_NAME_LIMIT = 30;

    private static final List<CCDConfig<StTaxCaseData, StTaxState, UserRole>> EVENTS = List.of(
        new StTaxCreateCase(),
        new StTaxPreAcceptanceCheck(),
        new StTaxRecordReturnedInformation(),
        new StTaxCategoriseAndAcknowledge(),
        new StTaxRecordStatementOfCase(),
        new StTaxIssueDirections(),
        new StTaxChangeTrack(),
        new StTaxRequestHearing(),
        new StTaxListHearing(),
        new StTaxRecordHearing(),
        new StTaxIssueDecision(),
        new StTaxApplyAfterDecision(),
        new StTaxDecideApplicationAfterDecision(),
        new StTaxStayCase(),
        new StTaxLiftStay(),
        new StTaxWithdrawOrSettle(),
        new StTaxCloseCase(),
        new StTaxAddNote());

    @Test
    void shouldRegisterTheCaseTypeFromTheServiceCode() {
        final ConfigBuilderImpl<StTaxCaseData, StTaxState, UserRole> builder = configBuilder();

        new StTaxCaseTypeConfig().configure(builder);

        assertThat(CcdServiceCode.ST_TAX.getCaseType()).isEqualTo(CcdCaseType.TAX);
        assertThat(CcdCaseType.TAX.getCaseTypeName()).isEqualTo("StTax");
        assertThat(CcdServiceCode.ST_TAX.getJurisdiction())
            .isEqualTo(CcdJurisdiction.CRIMINAL_INJURIES_COMPENSATION);
    }

    @Test
    void shouldDeclareTheWholeProgression() {
        assertThat(events().keySet()).containsExactlyInAnyOrder(
            "create-case",
            "pre-acceptance-check",
            "record-returned-information",
            "categorise-and-acknowledge",
            "record-statement-of-case",
            "issue-directions",
            "change-track",
            "request-hearing",
            "list-hearing",
            "record-hearing",
            "issue-decision",
            "apply-after-decision",
            "decide-application-after-decision",
            "stay-case",
            "lift-stay",
            "withdraw-or-settle",
            "close-case",
            "add-note");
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
        final Map<String, Event<StTaxCaseData, UserRole, StTaxState>> events = events();

        assertThat(events.get("create-case").getGrants().keySet())
            .contains(ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_CASEWORKER);
        assertThat(events.get("issue-directions").getGrants().get(ST_CIC_SENIOR_CASEWORKER))
            .describedAs("the registrar issues directions")
            .hasSize(3);
        assertThat(events.get("issue-directions").getGrants().get(ST_CIC_HEARING_CENTRE_ADMIN))
            .describedAs("other actors can read the event in the history but not run it")
            .hasSize(1);
        assertThat(events.get("issue-decision").getGrants().get(ST_CIC_JUDGE)).hasSize(3);
        assertThat(events.get("decide-application-after-decision").getGrants().get(ST_CIC_JUDGE)).hasSize(3);
        assertThat(events.get("change-track").getGrants().keySet())
            .contains(ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_SENIOR_CASEWORKER);
        assertThat(events.get("stay-case").getGrants().keySet())
            .contains(ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_SENIOR_CASEWORKER);
        assertThat(events.get("add-note").getGrants().keySet())
            .contains(ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_SENIOR_CASEWORKER, ST_CIC_JUDGE);
    }

    @Test
    void shouldDeclareWhereEachBranchingEventCanGo() {
        final Map<String, Event<StTaxCaseData, UserRole, StTaxState>> events = events();

        assertThat(events.get("create-case").getPreState()).isEmpty();
        assertThat(events.get("create-case").getPostState()).containsExactly(Received);
        assertThat(events.get("pre-acceptance-check").getPostState()).containsExactlyInAnyOrder(Accepted, Returned);
        assertThat(events.get("record-returned-information").getPreState()).containsExactly(Returned);
        assertThat(events.get("record-returned-information").getPostState())
            .containsExactlyInAnyOrder(Received, Closed);
        assertThat(events.get("categorise-and-acknowledge").getPostState())
            .containsExactlyInAnyOrder(AwaitingStatementOfCase, ReadyToList);
        assertThat(events.get("record-statement-of-case").getPostState())
            .containsExactlyInAnyOrder(AwaitingDecision, WithRegistrar);
        assertThat(events.get("change-track").getPreState())
            .containsExactlyInAnyOrder(AwaitingStatementOfCase, WithRegistrar, ReadyToList);
        assertThat(events.get("change-track").getPostState())
            .containsExactlyInAnyOrder(AwaitingStatementOfCase, ReadyToList, AwaitingDecision, WithRegistrar);
        assertThat(events.get("record-hearing").getPostState()).containsExactlyInAnyOrder(AwaitingDecision, ReadyToList);
        assertThat(events.get("decide-application-after-decision").getPostState())
            .containsExactlyInAnyOrder(ReadyToList, Decided, Closed);
        assertThat(events.get("stay-case").getPreState())
            .containsExactlyInAnyOrder(Accepted, AwaitingStatementOfCase, WithRegistrar, ReadyToList, Listed);
        assertThat(events.get("stay-case").getPostState()).containsExactly(Stayed);
        assertThat(events.get("lift-stay").getPreState()).containsExactly(Stayed);
        assertThat(events.get("withdraw-or-settle").getPreState())
            .hasSize(StTaxState.values().length - 2)
            .doesNotContain(Decided, Closed);
        assertThat(events.get("close-case").getPreState()).containsExactly(Decided);
        assertThat(events.get("apply-after-decision").getPostState()).containsExactly(PermissionToAppeal);
    }

    @Test
    void shouldOnlyOfferRequestHearingOnThePaperTrack() {
        assertThat(events().get("request-hearing").getShowCondition())
            .isEqualTo("catTrack=\"DEFAULT_PAPER\"");
    }

    private Map<String, Event<StTaxCaseData, UserRole, StTaxState>> events() {
        final ConfigBuilderImpl<StTaxCaseData, StTaxState, UserRole> builder = configBuilder();
        EVENTS.forEach(event -> event.configure(builder));
        return getEventsFrom(builder);
    }
}
