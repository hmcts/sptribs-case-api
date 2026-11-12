package uk.gov.hmcts.sptribs.nonrents.event;

import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsClosure;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.SUPER_USER;

/**
 * What the Non-Rents events share: who acts in the process, and how a callback ends.
 *
 * <p>Each event is granted to the actors who perform it, plus the super user. Every other
 * actor gets it history-only, so the whole progression stays readable in the case history
 * whoever is looking.
 */
final class StNonRentsEvents {

    static final UserRole[] ADMIN = {ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_CASEWORKER};
    static final UserRole[] LEGAL_OFFICER = {ST_CIC_SENIOR_CASEWORKER};
    static final UserRole[] JUDGE = {ST_CIC_JUDGE};

    private static final Set<UserRole> ALL_ACTORS = EnumSet.of(
        ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_CASEWORKER, ST_CIC_SENIOR_CASEWORKER, ST_CIC_JUDGE);

    private StNonRentsEvents() {
    }

    static UserRole[] actors(final UserRole[]... groups) {
        return Stream.concat(Stream.of(SUPER_USER), Arrays.stream(groups).flatMap(Arrays::stream))
            .distinct()
            .toArray(UserRole[]::new);
    }

    static UserRole[] observers(final UserRole[]... groups) {
        final Set<UserRole> others = EnumSet.copyOf(ALL_ACTORS);
        Arrays.stream(groups).flatMap(Arrays::stream).forEach(others::remove);
        return others.toArray(UserRole[]::new);
    }

    static AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> moveTo(
        final StNonRentsCaseData data, final StNonRentsState state) {
        return AboutToStartOrSubmitResponse.<StNonRentsCaseData, StNonRentsState>builder()
            .data(data)
            .state(state)
            .build();
    }

    static AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> unchanged(final StNonRentsCaseData data) {
        return AboutToStartOrSubmitResponse.<StNonRentsCaseData, StNonRentsState>builder()
            .data(data)
            .build();
    }

    static AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> reject(
        final StNonRentsCaseData data, final String error) {
        return AboutToStartOrSubmitResponse.<StNonRentsCaseData, StNonRentsState>builder()
            .data(data)
            .errors(List.of(error))
            .build();
    }

    /**
     * Closes the case for {@code reason}, keeping any details the user already gave.
     */
    static AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> close(
        final StNonRentsCaseData data, final StNonRentsCloseReason reason, final String details) {
        final StNonRentsClosure closure = data.getClosure();
        closure.setReason(reason);
        if (details != null) {
            closure.setDetails(details);
        }
        closure.setClosedDate(LocalDate.now());
        return moveTo(data, StNonRentsState.Closed);
    }
}
