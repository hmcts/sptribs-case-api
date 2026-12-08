package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxDirections;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.REGISTRAR;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.WithRegistrar;

/**
 * {@code issue-directions} — WithRegistrar to ReadyToList.
 *
 * <p>After the statement of case the registrar decides what the case needs: low-end or
 * high-end directions, and an estimate of how long the hearing will take.
 */
@Component
public class StTaxIssueDirections implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("issue-directions")
            .forStateTransition(WithRegistrar, ReadyToList)
            .name("Issue directions")
            .description("Issue the registrar's directions and send the case for listing")
            .grant(CREATE_READ_UPDATE, actors(REGISTRAR))
            .grantHistoryOnly(observers(REGISTRAR))
            .fields()
            .page("issueDirectionsPage")
                .pageLabel("Directions")
                .complex(StTaxCaseData::getDirections)
                    .mandatory(StTaxDirections::getLevel)
                    .mandatory(StTaxDirections::getText)
                    .mandatory(StTaxDirections::getTimeEstimate)
                    .done()
            .done();
    }
}
