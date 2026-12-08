package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxPostDecision;
import uk.gov.hmcts.sptribs.tax.model.StTaxPostDecisionKind;
import uk.gov.hmcts.sptribs.tax.model.StTaxPostDecisionOutcome;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.JUDGE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.close;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.model.StTaxDisposal.PTA_REFUSED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxDisposal.TRANSFERRED_TO_UPPER_TRIBUNAL;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Closed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Decided;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.PermissionToAppeal;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

/**
 * {@code decide-application-after-decision} — PermissionToAppeal to ReadyToList, Decided or
 * Closed.
 *
 * <p>Setting a decision aside sends the case back to be heard again; refusing leaves the
 * decision standing. Permission to appeal ends this tribunal's part either way: granted, the
 * case goes to the Upper Tribunal; refused, it closes.
 */
@Component
public class StTaxDecideApplicationAfterDecision implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("decide-application-after-decision")
            .forStateTransition(PermissionToAppeal, EnumSet.of(ReadyToList, Decided, Closed))
            .name("Decide set aside or PTA")
            .description("Decide the application to set aside, or for permission to appeal")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(JUDGE))
            .grantHistoryOnly(observers(JUDGE))
            .fields()
            .page("decideApplicationPage")
                .pageLabel("Decide the application")
                .complex(StTaxCaseData::getPostDecision)
                    .readonly(StTaxPostDecision::getKind)
                    .readonly(StTaxPostDecision::getReceivedDate)
                    .readonly(StTaxPostDecision::getInTime)
                    .mandatory(StTaxPostDecision::getOutcome)
                    .mandatory(StTaxPostDecision::getReasons, "postOutcome=\"REFUSED\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        final StTaxPostDecisionKind kind = data.getPostDecision().getKind();
        final StTaxPostDecisionOutcome outcome = data.getPostDecision().getOutcome();
        if (kind == null || outcome == null) {
            return reject(data, "Say what was applied for and whether it is granted or refused");
        }

        final boolean granted = outcome == StTaxPostDecisionOutcome.GRANTED;
        if (kind == StTaxPostDecisionKind.SET_ASIDE) {
            return moveTo(data, granted ? ReadyToList : Decided);
        }
        return close(data, granted ? TRANSFERRED_TO_UPPER_TRIBUNAL : PTA_REFUSED, null);
    }
}
