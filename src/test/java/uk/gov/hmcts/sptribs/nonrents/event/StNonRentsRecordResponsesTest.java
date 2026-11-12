package uk.gov.hmcts.sptribs.nonrents.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsResponsesOutcome;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.STRUCK_OUT;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsResponsesOutcome.ALL_RECEIVED;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsResponsesOutcome.APPLICANT_MISSING_CLOSE;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsResponsesOutcome.APPLICANT_MISSING_REFER;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsResponsesOutcome.RESPONDENT_MISSING_PROCEED;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingResponses;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;

class StNonRentsRecordResponsesTest {

    private final StNonRentsRecordResponses event = new StNonRentsRecordResponses();

    @Test
    void shouldPrepareTheCaseWhenAllResponsesAreInAndItCanContinue() {
        assertThat(submit(ALL_RECEIVED, YesOrNo.YES).getState()).isEqualTo(CasePreparation);
    }

    @Test
    void shouldReferToAJudgeWhenAllResponsesAreInButMoreDirectionsAreNeeded() {
        final var response = submit(ALL_RECEIVED, YesOrNo.NO);

        assertThat(response.getState()).isEqualTo(AwaitingDirections);
        assertThat(response.getData().getReferral().getReferredFromState()).isEqualTo("AwaitingResponses");
    }

    @Test
    void shouldProceedWithoutAMissingRespondent() {
        assertThat(submit(RESPONDENT_MISSING_PROCEED, null).getState()).isEqualTo(CasePreparation);
    }

    @Test
    void shouldReferAMissingApplicantToAJudge() {
        assertThat(submit(APPLICANT_MISSING_REFER, null).getState()).isEqualTo(AwaitingDirections);
    }

    @Test
    void shouldStrikeOutAMissingApplicantWhenToldTo() {
        final var response = submit(APPLICANT_MISSING_CLOSE, null);

        assertThat(response.getState()).isEqualTo(Closed);
        assertThat(response.getData().getClosure().getReason()).isEqualTo(STRUCK_OUT);
    }

    private AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> submit(
        final StNonRentsResponsesOutcome outcome, final YesOrNo caseContinues) {
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getResponses().setOutcome(outcome);
        data.getResponses().setCaseContinues(caseContinues);
        return event.aboutToSubmit(caseIn(AwaitingResponses, data), caseIn(AwaitingResponses, data));
    }
}
