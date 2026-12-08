package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxDecision;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.time.LocalDate;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.JUDGE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Decided;

/**
 * {@code issue-decision} — AwaitingDecision to Decided. The judge records the outcome, and the
 * decision is issued to the parties the day it is recorded.
 */
@Component
public class StTaxIssueDecision implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("issue-decision")
            .forStateTransition(AwaitingDecision, Decided)
            .name("Issue decision")
            .description("Record and issue the tribunal's decision")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(JUDGE))
            .grantHistoryOnly(observers(JUDGE))
            .fields()
            .page("issueDecisionPage")
                .pageLabel("Decision")
                .complex(StTaxCaseData::getDecision)
                    .mandatory(StTaxDecision::getOutcome)
                    .mandatory(StTaxDecision::getDecisionDate)
                    .mandatory(StTaxDecision::getSummary)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        data.getDecision().setIssuedDate(LocalDate.now());
        return moveTo(data, Decided);
    }
}
