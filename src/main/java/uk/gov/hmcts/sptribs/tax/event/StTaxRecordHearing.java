package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxHearingRecord;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Listed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

/**
 * {@code record-hearing} — Listed to AwaitingDecision, or back to ReadyToList.
 *
 * <p>A hearing that took place awaits the judge's decision. One that was adjourned or
 * postponed has to be listed again.
 */
@Component
public class StTaxRecordHearing implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("record-hearing")
            .forStateTransition(Listed, EnumSet.of(AwaitingDecision, ReadyToList))
            .name("Record hearing")
            .description("Record what happened at the hearing")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("recordHearingPage")
                .pageLabel("Hearing outcome")
                .complex(StTaxCaseData::getHearingRecord)
                    .mandatory(StTaxHearingRecord::getOutcome)
                    .optional(StTaxHearingRecord::getNotes)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        if (data.getHearingRecord().getOutcome() == null) {
            return reject(data, "Say what happened at the hearing");
        }
        return moveTo(data, switch (data.getHearingRecord().getOutcome()) {
            case HEARD -> AwaitingDecision;
            case ADJOURNED, POSTPONED -> ReadyToList;
        });
    }
}
