package uk.gov.hmcts.sptribs.nonrents.search;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.SearchField;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.util.List;

/**
 * Search and work-basket layouts for the Non-Rents case type.
 *
 * <p>All four are required: the definition store refuses to import a case type with an empty
 * layout sheet.
 *
 * <p>The application type is the column that matters: one case list holds every kind of
 * non-rent application, so it is how a caseworker tells them apart.
 */
@Component
public class StNonRentsSearchFields implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    private static final List<SearchField<UserRole>> FIELDS = List.of(
        SearchField.<UserRole>builder().id("[CASE_REFERENCE]").label("Case number").build(),
        SearchField.<UserRole>builder().id("[STATE]").label("Status").build(),
        SearchField.<UserRole>builder().id("appApplicationType").label("Application type").build(),
        SearchField.<UserRole>builder().id("appReceivedDate").label("Date received").build()
    );

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.searchInputFields().fields(FIELDS);
        configBuilder.searchResultFields().fields(FIELDS);
        configBuilder.workBasketInputFields().fields(FIELDS);
        configBuilder.workBasketResultFields().fields(FIELDS);
    }
}
