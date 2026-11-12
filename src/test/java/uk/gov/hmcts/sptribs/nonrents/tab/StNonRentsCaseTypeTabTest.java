package uk.gov.hmcts.sptribs.nonrents.tab;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.Tab;
import uk.gov.hmcts.ccd.sdk.api.TabField;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsTestUtil.ccdFieldIds;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsTestUtil.configBuilder;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsTestUtil.tabsFrom;

class StNonRentsCaseTypeTabTest {

    private final StNonRentsCaseTypeTab caseTypeTab = new StNonRentsCaseTypeTab();

    @Test
    void shouldOnlyReferenceFieldsThatExistOnTheCaseData() throws IllegalAccessException {
        final Set<String> known = ccdFieldIds();

        for (Tab<StNonRentsCaseData, UserRole> tab : configuredTabs()) {
            for (TabField field : tab.getFields()) {
                assertThat(known)
                    .describedAs("tab '%s' shows field '%s', which the case data does not produce. "
                        + "Tabs address fields by id, so a typo here is invisible to the compiler "
                        + "and shows up as an empty column in XUI.", tab.getTabID(), field.getId())
                    .contains(field.getId());
            }
        }
    }

    @Test
    void shouldShowEveryFieldSomewhere() throws IllegalAccessException {
        final List<String> shown = configuredTabs().stream()
            .flatMap(tab -> tab.getFields().stream())
            .map(TabField::getId)
            .toList();

        assertThat(shown).containsAll(ccdFieldIds());
    }

    @Test
    void shouldGroupTheCaseIntoTheExpectedTabs() throws IllegalAccessException {
        assertThat(configuredTabs())
            .extracting(Tab::getTabID)
            .containsExactly(
                "summary",
                "parties",
                "property",
                "site",
                "applicationDetails",
                "fees",
                "vetting",
                "directionsAndResponses",
                "hearing",
                "decisionAndPta",
                "closure");
    }

    @Test
    void shouldShowThePropertyAndSiteTabsOnlyWhereTheyApply() throws IllegalAccessException {
        final List<Tab<StNonRentsCaseData, UserRole>> tabs = configuredTabs();

        assertThat(tabs).filteredOn(tab -> "property".equals(tab.getTabID()))
            .extracting(Tab::getShowCondition)
            .containsExactly("appSubjectShape=\"PROPERTY\"");
        assertThat(tabs).filteredOn(tab -> "site".equals(tab.getTabID()))
            .extracting(Tab::getShowCondition)
            .containsExactly("appSubjectShape=\"SITE\"");
    }

    @Test
    void shouldGrantEveryTabToTheCaseworker() throws IllegalAccessException {
        assertThat(configuredTabs())
            .allSatisfy(tab -> assertThat(tab.getForRolesAsString()).contains("caseworker"));
    }

    private List<Tab<StNonRentsCaseData, UserRole>> configuredTabs() throws IllegalAccessException {
        final ConfigBuilderImpl<StNonRentsCaseData, StNonRentsState, UserRole> builder = configBuilder();
        caseTypeTab.configure(builder);
        return tabsFrom(builder);
    }
}
