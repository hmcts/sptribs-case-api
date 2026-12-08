package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxPreAcceptance;
import uk.gov.hmcts.sptribs.tax.model.StTaxReturned;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTimeLimits;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.close;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.model.StTaxDisposal.RETURNED_NOT_PURSUED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxReturnOutcome.INFORMATION_RECEIVED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxReturnOutcome.NOT_PURSUED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Closed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Received;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Returned;

/**
 * {@code record-returned-information} — Returned to Received, or Closed.
 *
 * <p>When the appellant sends back what was missing, the case goes back to Received to be
 * checked again; the late reasons can be updated here so the check can pass. If nothing comes
 * back, the case closes as returned and not pursued.
 */
@Component
public class StTaxRecordReturnedInformation implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("record-returned-information")
            .forStateTransition(Returned, EnumSet.of(Received, Closed))
            .name("Record returned information")
            .description("Record whether the appellant sent back what was missing")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("returnedInformationPage")
                .pageLabel("Returned appeal")
                .complex(StTaxCaseData::getPreAcceptance)
                    .readonly(StTaxPreAcceptance::getMissingInformation)
                    .done()
                .complex(StTaxCaseData::getReturned)
                    .mandatory(StTaxReturned::getOutcome)
                    .mandatory(StTaxReturned::getInformationReceivedDate, "retOutcome=\"INFORMATION_RECEIVED\"")
                    .optional(StTaxReturned::getNotes)
                    .done()
                .complex(StTaxCaseData::getTimeLimits)
                    .optional(StTaxTimeLimits::getLateReasons, "retOutcome=\"INFORMATION_RECEIVED\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        if (data.getReturned().getOutcome() == INFORMATION_RECEIVED) {
            return moveTo(data, Received);
        }
        if (data.getReturned().getOutcome() == NOT_PURSUED) {
            return close(data, RETURNED_NOT_PURSUED, data.getReturned().getNotes());
        }
        return reject(data, "Say whether the appellant sent back the information");
    }
}
