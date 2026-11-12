package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDecision;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsPermissionToAppeal;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.JUDGE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.close;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.moveTo;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.reject;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.PERMISSION_TO_APPEAL_REFUSED;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCloseReason.TRANSFERRED_TO_UPPER_TRIBUNAL;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Closed;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Decided;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.PermissionToAppeal;

/**
 * {@code decide-pta} — PermissionToAppeal to Decided, or Closed.
 *
 * <p>The judge first considers reviewing their own decision. A review updates the decision and
 * returns the case to Decided. Without one, permission is granted — the case goes to the Upper
 * Tribunal — or refused, and either way this tribunal's part ends.
 */
@Component
public class StNonRentsDecidePta implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    private static final String REVIEWED = "ptaDecisionReviewed=\"Yes\"";

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("decide-pta")
            .forStateTransition(PermissionToAppeal, EnumSet.of(Decided, Closed))
            .name("Decide permission to appeal")
            .description("Review the decision, or grant or refuse permission to appeal")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(JUDGE))
            .grantHistoryOnly(observers(JUDGE))
            .fields()
            .page("decidePtaPage")
                .pageLabel("Permission to appeal")
                .complex(StNonRentsCaseData::getPermissionToAppeal)
                    .readonly(StNonRentsPermissionToAppeal::getRequestedDate)
                    .readonly(StNonRentsPermissionToAppeal::getRequestedBy)
                    .mandatory(StNonRentsPermissionToAppeal::getDecisionReviewed)
                    .mandatory(StNonRentsPermissionToAppeal::getGranted, "ptaDecisionReviewed=\"No\"")
                    .optional(StNonRentsPermissionToAppeal::getNotes)
                    .done()
                .complex(StNonRentsCaseData::getDecision)
                    .mandatory(StNonRentsDecision::getUpdatedDecisionDate, REVIEWED)
                    .mandatory(StNonRentsDecision::getUpdatedDecisionSummary, REVIEWED)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StNonRentsCaseData, StNonRentsState> aboutToSubmit(
        final CaseDetails<StNonRentsCaseData, StNonRentsState> details,
        final CaseDetails<StNonRentsCaseData, StNonRentsState> beforeDetails) {

        final StNonRentsCaseData data = details.getData();
        final StNonRentsPermissionToAppeal pta = data.getPermissionToAppeal();
        if (pta.getDecisionReviewed() == YesOrNo.YES) {
            final StNonRentsDecision decision = data.getDecision();
            if (decision.getUpdatedDecisionDate() == null || decision.getUpdatedDecisionSummary() == null) {
                return reject(data, "Give the date and a summary of the updated decision");
            }
            return moveTo(data, Decided);
        }
        if (pta.getGranted() == YesOrNo.YES) {
            return close(data, TRANSFERRED_TO_UPPER_TRIBUNAL, null);
        }
        if (pta.getGranted() == YesOrNo.NO) {
            return close(data, PERMISSION_TO_APPEAL_REFUSED, null);
        }
        return reject(data, "Say whether permission to appeal is granted");
    }
}
