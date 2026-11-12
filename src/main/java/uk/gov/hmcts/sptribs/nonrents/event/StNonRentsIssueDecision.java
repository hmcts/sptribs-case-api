package uk.gov.hmcts.sptribs.nonrents.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsDecision;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.JUDGE;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.actors;
import static uk.gov.hmcts.sptribs.nonrents.event.StNonRentsEvents.observers;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState.Decided;

/**
 * {@code issue-decision} — AwaitingDecision to Decided. The case stays open after a decision
 * so a party can still ask for permission to appeal.
 */
@Component
public class StNonRentsIssueDecision implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.event("issue-decision")
            .forStateTransition(AwaitingDecision, Decided)
            .name("Issue decision")
            .description("Record and issue the tribunal's decision")
            .grant(CREATE_READ_UPDATE, actors(JUDGE))
            .grantHistoryOnly(observers(JUDGE))
            .fields()
            .page("issueDecisionPage")
                .pageLabel("Decision")
                .complex(StNonRentsCaseData::getDecision)
                    .mandatory(StNonRentsDecision::getOutcome)
                    .mandatory(StNonRentsDecision::getDecisionDate)
                    .mandatory(StNonRentsDecision::getSummary)
                    .done()
            .done();
    }
}
