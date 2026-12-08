package uk.gov.hmcts.sptribs.tax.event;

import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxClosure;
import uk.gov.hmcts.sptribs.tax.model.StTaxDisposal;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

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
 * What the Tax events share: who acts in the process, the states a case can wait in, and how
 * a callback ends.
 *
 * <p>Each event is granted to the actors who perform it, plus the super user. Every other
 * actor gets it history-only, so the whole progression stays readable in the case history
 * whoever is looking.
 */
final class StTaxEvents {

    static final UserRole[] ADMIN = {ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_CASEWORKER};
    static final UserRole[] REGISTRAR = {ST_CIC_SENIOR_CASEWORKER};
    static final UserRole[] JUDGE = {ST_CIC_JUDGE};

    /** States a case can be stayed from, and returned to when the stay is lifted. */
    static final EnumSet<StTaxState> STAYABLE = EnumSet.of(
        StTaxState.Accepted,
        StTaxState.AwaitingStatementOfCase,
        StTaxState.WithRegistrar,
        StTaxState.ReadyToList,
        StTaxState.Listed);

    /** States the track can change in. */
    static final EnumSet<StTaxState> TRACK_CHANGEABLE = EnumSet.of(
        StTaxState.AwaitingStatementOfCase,
        StTaxState.WithRegistrar,
        StTaxState.ReadyToList);

    private static final Set<UserRole> ALL_ACTORS = EnumSet.of(
        ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_CASEWORKER, ST_CIC_SENIOR_CASEWORKER, ST_CIC_JUDGE);

    private static final int DEFAULT_PAPER_SOC_DAYS = 42;
    private static final int SOC_DAYS = 60;

    private StTaxEvents() {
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

    static AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> moveTo(
        final StTaxCaseData data, final StTaxState state) {
        return AboutToStartOrSubmitResponse.<StTaxCaseData, StTaxState>builder()
            .data(data)
            .state(state)
            .build();
    }

    static AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> unchanged(final StTaxCaseData data) {
        return AboutToStartOrSubmitResponse.<StTaxCaseData, StTaxState>builder()
            .data(data)
            .build();
    }

    static AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> reject(
        final StTaxCaseData data, final String... errors) {
        return reject(data, List.of(errors));
    }

    static AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> reject(
        final StTaxCaseData data, final List<String> errors) {
        return AboutToStartOrSubmitResponse.<StTaxCaseData, StTaxState>builder()
            .data(data)
            .errors(errors)
            .build();
    }

    /**
     * Closes the case with {@code disposal}, keeping any details the user already gave.
     */
    static AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> close(
        final StTaxCaseData data, final StTaxDisposal disposal, final String details) {
        final StTaxClosure closure = data.getClosure();
        closure.setDisposalType(disposal);
        if (details != null) {
            closure.setDetails(details);
        }
        closure.setClosedDate(LocalDate.now());
        return moveTo(data, StTaxState.Closed);
    }

    /**
     * When HMRC's statement of case is due: 42 days after acknowledgement on the default paper
     * track, 60 on the standard and complex tracks, and none on the basic track, which has no
     * statement of case.
     */
    static LocalDate socDueDate(final StTaxTrack track, final LocalDate acknowledged) {
        return switch (track) {
            case DEFAULT_PAPER -> acknowledged.plusDays(DEFAULT_PAPER_SOC_DAYS);
            case STANDARD, COMPLEX -> acknowledged.plusDays(SOC_DAYS);
            case BASIC -> null;
        };
    }
}
