package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxClosure;
import uk.gov.hmcts.sptribs.tax.model.StTaxHearingMode;
import uk.gov.hmcts.sptribs.tax.model.StTaxNote;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxWithdrawalType;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxDisposal.DECIDED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxDisposal.SETTLED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxDisposal.WITHDRAWN;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Closed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Decided;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Listed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

class StTaxSimpleEventsTest {

    @Test
    void shouldIssueTheDecisionToday() {
        final StTaxCaseData data = StTaxCaseData.builder().build();

        final var response = new StTaxIssueDecision()
            .aboutToSubmit(caseIn(AwaitingDecision, data), caseIn(AwaitingDecision, data));

        assertMovesTo(response, Decided);
        assertThat(response.getData().getDecision().getIssuedDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void shouldTurnAPaperCaseIntoAnOralOneWhenTheAppellantRequestsAHearing() {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getHearingPreference().setPreference(StTaxHearingMode.PAPER);

        final var response = new StTaxRequestHearing()
            .aboutToSubmit(caseIn(AwaitingDecision, data), caseIn(AwaitingDecision, data));

        assertMovesTo(response, ReadyToList);
        assertThat(response.getData().getHearingPreference().getPreference()).isEqualTo(StTaxHearingMode.ORAL);
        assertThat(response.getData().getHearingPreference().getAskedForHearing()).isEqualTo(YesOrNo.YES);
    }

    @Test
    void shouldCloseAWithdrawnCase() {
        final var response = withdrawOrSettle(StTaxWithdrawalType.WITHDRAWN);

        assertMovesTo(response, Closed);
        assertThat(response.getData().getClosure().getDisposalType()).isEqualTo(WITHDRAWN);
        assertThat(response.getData().getClosure().getClosedDate()).isEqualTo(LocalDate.now());
    }

    @Test
    void shouldCloseASettledCase() {
        final var response = withdrawOrSettle(StTaxWithdrawalType.SETTLED);

        assertMovesTo(response, Closed);
        assertThat(response.getData().getClosure().getDisposalType()).isEqualTo(SETTLED);
    }

    @Test
    void shouldRefuseToWithdrawOrSettleWithoutSayingWhich() {
        assertRefused(withdrawOrSettle(null));
    }

    @Test
    void shouldCloseADecidedCaseAsDecided() {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.setClosure(StTaxClosure.builder().details("No application made").build());

        final var response = new StTaxCloseCase().aboutToSubmit(caseIn(Decided, data), caseIn(Decided, data));

        assertMovesTo(response, Closed);
        assertThat(response.getData().getClosure().getDisposalType()).isEqualTo(DECIDED);
        assertThat(response.getData().getClosure().getDetails()).isEqualTo("No application made");
    }

    @Test
    void shouldDateUndatedNotesAndKeepTheState() {
        final LocalDate earlier = LocalDate.of(2026, 1, 5);
        final StTaxCaseData data = StTaxCaseData.builder()
            .notes(List.of(
                ListValue.<StTaxNote>builder().value(StTaxNote.builder().author("Ann").note("New").build()).build(),
                ListValue.<StTaxNote>builder()
                    .value(StTaxNote.builder().author("Bob").note("Old").date(earlier).build()).build()))
            .build();

        final var response = new StTaxAddNote().aboutToSubmit(caseIn(Listed, data), caseIn(Listed, data));

        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getState()).isNull();
        assertThat(response.getData().getNotes()).extracting(note -> note.getValue().getDate())
            .containsExactly(LocalDate.now(), earlier);
    }

    @Test
    void shouldAcceptNoNotes() {
        final StTaxCaseData data = StTaxCaseData.builder().build();

        assertThat(new StTaxAddNote().aboutToSubmit(caseIn(Listed, data), caseIn(Listed, data)).getErrors())
            .isNullOrEmpty();
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> withdrawOrSettle(final StTaxWithdrawalType type) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getClosure().setWithdrawOrSettle(type);
        return new StTaxWithdrawOrSettle().aboutToSubmit(caseIn(Listed, data), caseIn(Listed, data));
    }
}
