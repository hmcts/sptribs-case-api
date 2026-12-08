package uk.gov.hmcts.sptribs.tax.search;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.SearchField;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.util.List;

/**
 * Search and work-basket layouts for the Tax case type.
 *
 * <p>All four are required: the definition store refuses to import a case type with an empty
 * layout sheet.
 *
 * <p>The case kind, track and respondent are the columns that matter: one case list holds
 * every kind of Tax case, and the track is what a caseworker sorts the work by.
 */
@Component
public class StTaxSearchFields implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    private static final List<SearchField<UserRole>> FIELDS = List.of(
        SearchField.<UserRole>builder().id("[CASE_REFERENCE]").label("Case number").build(),
        SearchField.<UserRole>builder().id("[STATE]").label("Status").build(),
        SearchField.<UserRole>builder().id("appCaseKind").label("Appeal or application").build(),
        SearchField.<UserRole>builder().id("catTrack").label("Track").build(),
        SearchField.<UserRole>builder().id("appRespondent").label("Respondent").build(),
        SearchField.<UserRole>builder().id("tlDateLodged").label("Date lodged").build()
    );

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.searchInputFields().fields(FIELDS);
        configBuilder.searchResultFields().fields(FIELDS);
        configBuilder.workBasketInputFields().fields(FIELDS);
        configBuilder.workBasketResultFields().fields(FIELDS);
    }
}
