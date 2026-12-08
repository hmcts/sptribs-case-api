package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxPostDecision;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Decided;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.PermissionToAppeal;

/**
 * {@code apply-after-decision} — Decided to PermissionToAppeal.
 *
 * <p>A party can ask for the decision to be set aside, or for permission to appeal to the
 * Upper Tribunal. Following EX.1437 it is an application on this case, not a new connected
 * case.
 */
@Component
public class StTaxApplyAfterDecision implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("apply-after-decision")
            .forStateTransition(Decided, PermissionToAppeal)
            .name("Apply after decision")
            .description("Record an application to set aside, or for permission to appeal")
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("applyAfterDecisionPage")
                .pageLabel("Application after the decision")
                .complex(StTaxCaseData::getPostDecision)
                    .mandatory(StTaxPostDecision::getKind)
                    .mandatory(StTaxPostDecision::getReceivedDate)
                    .mandatory(StTaxPostDecision::getInTime)
                    .done()
            .done();
    }
}
