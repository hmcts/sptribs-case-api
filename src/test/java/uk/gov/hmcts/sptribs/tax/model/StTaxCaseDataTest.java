package uk.gov.hmcts.sptribs.tax.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxTestUtil.ccdFieldIds;
import static uk.gov.hmcts.sptribs.tax.StTaxTestUtil.unwrappedPrefixes;

class StTaxCaseDataTest {

    /** CCD's limit on a field id. Exceeding it fails at definition import, not at compile. */
    private static final int CCD_FIELD_ID_LIMIT = 70;

    @Test
    void shouldKeepEveryFieldIdWithinCcdsLimit() {
        final Set<String> ids = ccdFieldIds();

        assertThat(ids)
            .describedAs("the model produced no field ids, so the derivation is broken")
            .isNotEmpty();
        assertThat(ids)
            .describedAs("CCD rejects field ids longer than %d characters; shorten the "
                + "@JsonUnwrapped prefix rather than the field name", CCD_FIELD_ID_LIMIT)
            .allSatisfy(id -> assertThat(id.length()).isLessThanOrEqualTo(CCD_FIELD_ID_LIMIT));
    }

    @Test
    void shouldGiveEverySectionADistinctPrefix() {
        final List<String> prefixes = unwrappedPrefixes();

        assertThat(prefixes)
            .describedAs("two sections sharing a prefix would collide on any field they both "
                + "declare, and the collision is silent")
            .doesNotHaveDuplicates();
    }

    @Test
    void shouldCoverEverySection() {
        // 18 unwrapped sections plus the notes collection.
        assertThat(unwrappedPrefixes()).hasSize(18);
        assertThat(ccdFieldIds()).hasSize(75);
    }

    @Test
    void shouldDefaultEverySectionSoCallbacksCanWriteIntoIt() {
        final StTaxCaseData caseData = StTaxCaseData.builder().build();

        assertThat(caseData.getAppeal()).isNotNull();
        assertThat(caseData.getAppellant()).isNotNull();
        assertThat(caseData.getRepresentative()).isNotNull();
        assertThat(caseData.getDecisionAppealed()).isNotNull();
        assertThat(caseData.getTimeLimits()).isNotNull();
        assertThat(caseData.getHardship()).isNotNull();
        assertThat(caseData.getHearingPreference()).isNotNull();
        assertThat(caseData.getPreAcceptance()).isNotNull();
        assertThat(caseData.getReturned()).isNotNull();
        assertThat(caseData.getCategorisation()).isNotNull();
        assertThat(caseData.getStatementOfCase()).isNotNull();
        assertThat(caseData.getDirections()).isNotNull();
        assertThat(caseData.getListing()).isNotNull();
        assertThat(caseData.getHearingRecord()).isNotNull();
        assertThat(caseData.getDecision()).isNotNull();
        assertThat(caseData.getStay()).isNotNull();
        assertThat(caseData.getPostDecision()).isNotNull();
        assertThat(caseData.getClosure()).isNotNull();
    }
}
