package uk.gov.hmcts.sptribs.nonrents.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsApplicationType;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDeterminationRoute;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingResponses;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;

class StNonRentsGiveDirectionsTest {

    private final StNonRentsGiveDirections event = new StNonRentsGiveDirections();

    @Test
    void shouldGoStraightToCasePreparationForAPaperDetermination() {
        final var response = submit(StNonRentsDeterminationRoute.PAPER);

        assertThat(response.getState()).isEqualTo(CasePreparation);
    }

    @ParameterizedTest
    @EnumSource(value = StNonRentsDeterminationRoute.class, names = {"ORAL_HEARING", "INSPECTION_AND_HEARING"})
    void shouldWaitForResponsesBeforeAHearing(final StNonRentsDeterminationRoute route) {
        final var response = submit(route);

        assertThat(response.getState()).isEqualTo(AwaitingResponses);
    }

    @Test
    void shouldDefaultTheResponsesDueDateAndTheApplicationTypesRoute() {
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getApplication().setApplicationType(StNonRentsApplicationType.PH9);

        final var response = event.aboutToStart(caseIn(AwaitingDirections, data));

        assertThat(response.getData().getDirections().getResponsesDueDate())
            .isEqualTo(LocalDate.now().plusDays(StNonRentsGiveDirections.RESPONSE_DAYS));
        assertThat(response.getData().getDirections().getDeterminationRoute())
            .isEqualTo(StNonRentsDeterminationRoute.PAPER);
    }

    @Test
    void shouldKeepAResponsesDueDateAlreadyGiven() {
        final LocalDate given = LocalDate.of(2026, 12, 1);
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getDirections().setResponsesDueDate(given);

        final var response = event.aboutToStart(caseIn(AwaitingDirections, data));

        assertThat(response.getData().getDirections().getResponsesDueDate()).isEqualTo(given);
    }

    private AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> submit(
        final StNonRentsDeterminationRoute route) {
        final StNonRentsCaseData data = StNonRentsCaseData.builder().build();
        data.getDirections().setDeterminationRoute(route);
        return event.aboutToSubmit(caseIn(AwaitingDirections, data), caseIn(AwaitingDirections, data));
    }
}
