package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCompletenessOutcome;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsNoInformationAction;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsVetting;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.close;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.reject;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.OTHER;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingInformation;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Vetting;

/**
 * {@code record-further-info} — AwaitingInformation to Vetting, AwaitingDirections or Closed.
 *
 * <p>Information that arrives completes the application and returns it to vetting. If it does
 * not arrive, the administrator either refers the case to a judge or closes it.
 */
@Component
public class StNonRentsRecordFurtherInfo implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("record-further-info")
            .forStateTransition(AwaitingInformation, EnumSet.of(Vetting, AwaitingDirections, Closed))
            .name("Record further information")
            .description("Record whether the requested information has been received")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("recordFurtherInfoPage")
                .pageLabel("Further information")
                .complex(StNonRentsCaseData::getVetting)
                    .readonly(StNonRentsVetting::getInformationRequested)
                    .readonly(StNonRentsVetting::getInformationDueDate)
                    .mandatory(StNonRentsVetting::getInformationReceived)
                    .mandatory(StNonRentsVetting::getNoInformationAction, "vetInformationReceived=\"No\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        final StNonRentsVetting vetting = data.getVetting();
        if (vetting.getInformationReceived() == YesOrNo.YES) {
            vetting.setCompletenessOutcome(StNonRentsCompletenessOutcome.COMPLETE);
            return moveTo(data, Vetting);
        }
        if (vetting.getNoInformationAction() == StNonRentsNoInformationAction.REFER_TO_JUDGE) {
            data.getReferral().setReason("Requested information was not received");
            data.getReferral().setReferredFromState(AwaitingInformation.getName());
            return moveTo(data, AwaitingDirections);
        }
        if (vetting.getNoInformationAction() == StNonRentsNoInformationAction.CLOSE) {
            return close(data, OTHER, "Requested information was not received");
        }
        return reject(data, "Say whether to refer the case to a judge or close it");
    }
}
