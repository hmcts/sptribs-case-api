package uk.gov.hmcts.sptribs.nonrents.model;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsTestUtil.ccdFieldIds;
import static uk.gov.hmcts.sptribs.nonrents.StNonRentsTestUtil.unwrappedPrefixes;

class StNonRentsCaseDataTest {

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
        // 15 unwrapped sections plus the parties collection.
        assertThat(unwrappedPrefixes()).hasSize(15);
        assertThat(ccdFieldIds()).hasSize(71);
    }

    @Test
    void shouldDefaultEverySectionSoCallbacksCanWriteIntoIt() {
        final StNonRentsCaseData caseData = StNonRentsCaseData.builder().build();

        assertThat(caseData.getApplication()).isNotNull();
        assertThat(caseData.getProperty()).isNotNull();
        assertThat(caseData.getSite()).isNotNull();
        assertThat(caseData.getServiceCharges()).isNotNull();
        assertThat(caseData.getPitchFeeReview()).isNotNull();
        assertThat(caseData.getHearingPreference()).isNotNull();
        assertThat(caseData.getFees()).isNotNull();
        assertThat(caseData.getVetting()).isNotNull();
        assertThat(caseData.getDirections()).isNotNull();
        assertThat(caseData.getResponses()).isNotNull();
        assertThat(caseData.getHearing()).isNotNull();
        assertThat(caseData.getDecision()).isNotNull();
        assertThat(caseData.getPermissionToAppeal()).isNotNull();
        assertThat(caseData.getReferral()).isNotNull();
        assertThat(caseData.getClosure()).isNotNull();
    }
}
