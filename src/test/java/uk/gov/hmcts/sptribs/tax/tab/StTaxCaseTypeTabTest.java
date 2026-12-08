package uk.gov.hmcts.sptribs.tax.tab;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.Tab;
import uk.gov.hmcts.ccd.sdk.api.TabField;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxTestUtil.ccdFieldIds;
import static uk.gov.hmcts.sptribs.tax.StTaxTestUtil.configBuilder;
import static uk.gov.hmcts.sptribs.tax.StTaxTestUtil.tabsFrom;

class StTaxCaseTypeTabTest {

    private final StTaxCaseTypeTab caseTypeTab = new StTaxCaseTypeTab();

    @Test
    void shouldOnlyReferenceFieldsThatExistOnTheCaseData() throws IllegalAccessException {
        final Set<String> known = ccdFieldIds();

        for (Tab<StTaxCaseData, UserRole> tab : configuredTabs()) {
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
                "appeal",
                "parties",
                "preAcceptance",
                "progression",
                "hearing",
                "decision",
                "stay",
                "notes",
                "closure");
    }

    @Test
    void shouldShowAppealOnlyFieldsOnlyForAppeals() throws IllegalAccessException {
        final List<TabField> appealTab = configuredTabs().stream()
            .filter(tab -> "appeal".equals(tab.getTabID()))
            .flatMap(tab -> tab.getFields().stream())
            .toList();

        assertThat(appealTab).filteredOn(field -> "dapDecisionDate".equals(field.getId()))
            .extracting(TabField::getShowCondition)
            .containsExactly("appCaseKind=\"APPEAL\"");
        assertThat(appealTab).filteredOn(field -> "hsAppliedToHmrc".equals(field.getId()))
            .extracting(TabField::getShowCondition)
            .containsExactly("appTaxType=\"INDIRECT\"");
    }

    @Test
    void shouldGrantEveryTabToTheCaseworker() throws IllegalAccessException {
        assertThat(configuredTabs())
            .allSatisfy(tab -> assertThat(tab.getForRolesAsString()).contains("caseworker"));
    }

    private List<Tab<StTaxCaseData, UserRole>> configuredTabs() throws IllegalAccessException {
        final ConfigBuilderImpl<StTaxCaseData, StTaxState, UserRole> builder = configBuilder();
        caseTypeTab.configure(builder);
        return tabsFrom(builder);
    }
}
