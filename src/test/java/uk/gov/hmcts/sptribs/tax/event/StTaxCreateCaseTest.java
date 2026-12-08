package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseKind;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Received;

class StTaxCreateCaseTest {

    private final StTaxCreateCase event = new StTaxCreateCase();

    @Test
    void shouldAcceptAnAppealWithADecisionDate() {
        final var response = submit(appeal(LocalDate.of(2026, 10, 1)));

        assertThat(response.getErrors()).isNullOrEmpty();
    }

    @Test
    void shouldRefuseAnAppealWithoutADecisionDate() {
        final var response = submit(appeal(null));

        assertThat(response.getErrors()).containsExactly("Give the date of the decision being appealed");
    }

    @Test
    void shouldNotAskAnApplicationForADecisionDate() {
        final StTaxCaseData data = appeal(null);
        data.getAppeal().setCaseKind(StTaxCaseKind.APPLICATION);

        assertThat(submit(data).getErrors()).isNullOrEmpty();
    }

    @Test
    void shouldRefuseARepresentativeWhoseAuthorityIsNotSaid() {
        final StTaxCaseData data = appeal(LocalDate.of(2026, 10, 1));
        data.getRepresentative().setName("Pat Advisor");

        assertThat(submit(data).getErrors())
            .containsExactly("Say whether the representative is authorised to act for the appellant");
    }

    @Test
    void shouldAcceptARepresentativeWhoseAuthorityIsSaid() {
        final StTaxCaseData data = appeal(LocalDate.of(2026, 10, 1));
        data.getRepresentative().setName("Pat Advisor");
        data.getRepresentative().setAuthorised(YesOrNo.NO);

        assertThat(submit(data).getErrors()).isNullOrEmpty();
    }

    @Test
    void shouldRefuseAnAuthorityWithNoRepresentative() {
        final StTaxCaseData data = appeal(LocalDate.of(2026, 10, 1));
        data.getRepresentative().setAuthorised(YesOrNo.YES);

        assertThat(submit(data).getErrors()).containsExactly("Give the name of the representative");
    }

    private static StTaxCaseData appeal(final LocalDate decisionDate) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getAppeal().setCaseKind(StTaxCaseKind.APPEAL);
        data.getDecisionAppealed().setDecisionDate(decisionDate);
        return data;
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> submit(final StTaxCaseData data) {
        return event.aboutToSubmit(caseIn(Received, data), null);
    }
}
