package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDirections;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsResponses;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.ADMIN;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.close;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.STRUCK_OUT;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDirections;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingResponses;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.CasePreparation;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;

/**
 * {@code record-responses} — AwaitingResponses to CasePreparation, AwaitingDirections or Closed.
 *
 * <p>A missing respondent does not hold the case up. A missing applicant does: the case goes
 * back to a judge, or is struck out.
 */
@Component
public class StNonRentsRecordResponses implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("record-responses")
            .forStateTransition(AwaitingResponses, EnumSet.of(CasePreparation, AwaitingDirections, Closed))
            .name("Record responses")
            .description("Record the parties' responses to the directions")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("recordResponsesPage")
                .pageLabel("Responses")
                .complex(StNonRentsCaseData::getDirections)
                    .readonly(StNonRentsDirections::getResponsesDueDate)
                    .done()
                .complex(StNonRentsCaseData::getResponses)
                    .mandatory(StNonRentsResponses::getOutcome)
                    .mandatory(StNonRentsResponses::getCaseContinues, "respOutcome=\"ALL_RECEIVED\"")
                    .optional(StNonRentsResponses::getNotes)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        final StNonRentsResponses responses = data.getResponses();
        return switch (responses.getOutcome()) {
            case ALL_RECEIVED -> responses.getCaseContinues() == YesOrNo.YES
                ? moveTo(data, CasePreparation)
                : referToJudge(data, "Further directions needed after responses");
            case RESPONDENT_MISSING_PROCEED -> moveTo(data, CasePreparation);
            case APPLICANT_MISSING_REFER -> referToJudge(data, "Applicant has not complied with directions");
            case APPLICANT_MISSING_CLOSE -> close(data, STRUCK_OUT, "Applicant has not complied with directions");
        };
    }

    private AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> referToJudge(
        final StNonRentsCaseData data, final String reason) {
        data.getReferral().setReason(reason);
        data.getReferral().setReferredFromState(AwaitingResponses.getName());
        return moveTo(data, AwaitingDirections);
    }
}
