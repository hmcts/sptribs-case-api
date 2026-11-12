package uk.gov.hmcts.sptribs.nonrents.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.PERMISSION_TO_APPEAL_REFUSED;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.TRANSFERRED_TO_UPPER_TRIBUNAL;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Decided;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.PermissionToAppeal;

class StNonRentsDecidePtaTest {

    private final StNonRentsDecidePta event = new StNonRentsDecidePta();

    @Test
    void shouldReturnToDecidedWithTheUpdatedDecisionAfterAReview() {
        final StNonRentsCaseData data = data(YesOrNo.YES, null);
        data.getDecision().setUpdatedDecisionDate(LocalDate.of(2027, 3, 1));
        data.getDecision().setUpdatedDecisionSummary("Service charges reduced");

        final var response = submit(data);

        assertThat(response.getErrors()).isNullOrEmpty();
        assertThat(response.getState()).isEqualTo(Decided);
    }

    @Test
    void shouldRefuseAReviewWithoutTheUpdatedDecision() {
        final var response = submit(data(YesOrNo.YES, null));

        assertThat(response.getErrors()).hasSize(1);
        assertThat(response.getState()).isNull();
    }

    @Test
    void shouldSendTheCaseToTheUpperTribunalWhenPermissionIsGranted() {
        final var response = submit(data(YesOrNo.NO, YesOrNo.YES));

        assertThat(response.getState()).isEqualTo(Closed);
        assertThat(response.getData().getClosure().getReason()).isEqualTo(TRANSFERRED_TO_UPPER_TRIBUNAL);
    }

    @Test
    void shouldCloseTheCaseWhenPermissionIsRefused() {
        final var response = submit(data(YesOrNo.NO, YesOrNo.NO));

        assertThat(response.getState()).isEqualTo(Closed);
        assertThat(response.getData().getClosure().getReason()).isEqualTo(PERMISSION_TO_APPEAL_REFUSED);
    }

    private static StNonRentsCaseData data(final YesOrNo decisionReviewed, final YesOrNo granted) {
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getPermissionToAppeal().setDecisionReviewed(decisionReviewed);
        data.getPermissionToAppeal().setGranted(granted);
        return data;
    }

    private AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> submit(final StNonRentsCaseData data) {
        return event.aboutToSubmit(caseIn(PermissionToAppeal, data), caseIn(PermissionToAppeal, data));
    }
}
