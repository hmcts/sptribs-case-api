package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxAppeal;
import uk.gov.hmcts.sptribs.tax.model.StTaxAppealSubject;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxCategorisation;
import uk.gov.hmcts.sptribs.tax.model.StTaxDirections;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.socDueDate;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Accepted;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingStatementOfCase;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

/**
 * {@code categorise-and-acknowledge} — Accepted to AwaitingStatementOfCase, or ReadyToList.
 *
 * <p>The track decides the route. The basic track has no statement of case, so its directions
 * go in the acknowledgement and the case goes straight to listing. Every other track waits for
 * HMRC's statement of case.
 *
 * <p>{@link #aboutToStart} suggests a track from the subject and amount, following GLiMR's
 * "Appeal Categories" spreadsheet. It is only a suggestion: the clerk can pick another.
 */
@Component
public class StTaxCategoriseAndAcknowledge implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    /** Penalties up to this amount, in pence, are decided on the papers by default. */
    static final BigDecimal DEFAULT_PAPER_LIMIT_PENCE = BigDecimal.valueOf(200_000);

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("categorise-and-acknowledge")
            .forStateTransition(Accepted, EnumSet.of(AwaitingStatementOfCase, ReadyToList))
            .name("Categorise and acknowledge")
            .description("Set the track and acknowledge the appeal")
            .aboutToStartCallback(this::aboutToStart)
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("categorisePage")
                .pageLabel("Categorise and acknowledge")
                .complex(StTaxCaseData::getAppeal)
                    .readonly(StTaxAppeal::getAppealSubject)
                    .readonly(StTaxAppeal::getAmountInDispute)
                    .done()
                .complex(StTaxCaseData::getCategorisation)
                    .mandatory(StTaxCategorisation::getTrack)
                    .done()
                .complex(StTaxCaseData::getDirections)
                    .optional(StTaxDirections::getText, "catTrack=\"BASIC\"")
                    .optional(StTaxDirections::getTimeEstimate, "catTrack=\"BASIC\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToStart(
        final CaseDetails<StTaxCaseData, StTaxState> details) {

        final StTaxCaseData data = details.getData();
        if (data.getCategorisation().getTrack() == null) {
            data.getCategorisation().setTrack(
                suggestTrack(data.getAppeal().getAppealSubject(), data.getAppeal().getAmountInDispute()));
        }
        return StTaxEvents.unchanged(data);
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        final StTaxCategorisation categorisation = data.getCategorisation();
        final StTaxTrack track = categorisation.getTrack();
        if (track == null) {
            return reject(data, "Choose a track");
        }

        final LocalDate today = LocalDate.now();
        categorisation.setAcknowledgementDate(today);
        categorisation.setSocDueDate(socDueDate(track, today));
        return moveTo(data, track == StTaxTrack.BASIC ? ReadyToList : AwaitingStatementOfCase);
    }

    /**
     * The track GLiMR's categories give an appeal, or null where they leave it to the clerk.
     * Late filing and late payment penalties up to £2,000 are decided on the papers, any other
     * penalty or surcharge is basic, and assessments and restoration are standard.
     */
    static StTaxTrack suggestTrack(final StTaxAppealSubject subject, final String amountInPence) {
        if (subject == null) {
            return null;
        }
        return switch (subject) {
            case LATE_FILING_PENALTY, LATE_PAYMENT_PENALTY -> {
                final BigDecimal amount = parse(amountInPence);
                if (amount == null) {
                    yield null;
                }
                yield amount.compareTo(DEFAULT_PAPER_LIMIT_PENCE) <= 0 ? StTaxTrack.DEFAULT_PAPER : StTaxTrack.BASIC;
            }
            case VAT_DEFAULT_SURCHARGE, INACCURACY_PENALTY -> StTaxTrack.BASIC;
            case TAX_ASSESSMENT, RESTORATION -> StTaxTrack.STANDARD;
            case OTHER -> null;
        };
    }

    private static BigDecimal parse(final String amountInPence) {
        if (amountInPence == null || amountInPence.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(amountInPence.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
