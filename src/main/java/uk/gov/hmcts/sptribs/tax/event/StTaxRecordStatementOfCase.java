package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxCategorisation;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxStatementOfCase;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingStatementOfCase;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.WithRegistrar;

/**
 * {@code record-statement-of-case} — AwaitingStatementOfCase to AwaitingDecision, or
 * WithRegistrar.
 *
 * <p>A default paper case is decided on the papers once HMRC's statement of case is in; the
 * standard and complex tracks go to the registrar for directions. If the statement of case
 * says the case was put on the wrong track, it is not recorded: the track is changed first,
 * because that decides where the case goes.
 */
@Component
public class StTaxRecordStatementOfCase implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("record-statement-of-case")
            .forStateTransition(AwaitingStatementOfCase, EnumSet.of(AwaitingDecision, WithRegistrar))
            .name("Record statement of case")
            .description("Record that HMRC's statement of case has been received")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("statementOfCasePage")
                .pageLabel("Statement of case")
                .complex(StTaxCaseData::getCategorisation)
                    .readonly(StTaxCategorisation::getTrack)
                    .readonly(StTaxCategorisation::getSocDueDate)
                    .done()
                .complex(StTaxCaseData::getStatementOfCase)
                    .mandatory(StTaxStatementOfCase::getReceivedDate)
                    .mandatory(StTaxStatementOfCase::getSaysMiscategorised)
                    .mandatory(StTaxStatementOfCase::getSuggestedTrack, "socSaysMiscategorised=\"Yes\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        if (data.getStatementOfCase().getSaysMiscategorised() == YesOrNo.YES) {
            return reject(data, "The statement of case says the case is miscategorised. "
                + "Use Change track first, then record the statement of case");
        }
        return moveTo(data, data.getCategorisation().getTrack() == StTaxTrack.DEFAULT_PAPER
            ? AwaitingDecision : WithRegistrar);
    }
}
