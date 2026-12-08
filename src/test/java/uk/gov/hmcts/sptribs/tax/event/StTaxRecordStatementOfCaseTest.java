package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingStatementOfCase;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.WithRegistrar;

class StTaxRecordStatementOfCaseTest {

    private final StTaxRecordStatementOfCase event = new StTaxRecordStatementOfCase();

    @Test
    void shouldDecideADefaultPaperCaseOnThePapers() {
        assertMovesTo(submit(StTaxTrack.DEFAULT_PAPER, YesOrNo.NO), AwaitingDecision);
    }

    @ParameterizedTest
    @EnumSource(value = StTaxTrack.class, names = {"STANDARD", "COMPLEX"})
    void shouldSendStandardAndComplexCasesToTheRegistrar(final StTaxTrack track) {
        assertMovesTo(submit(track, YesOrNo.NO), WithRegistrar);
    }

    @ParameterizedTest
    @EnumSource(StTaxTrack.class)
    void shouldRefuseAStatementOfCaseThatSaysTheCaseIsMiscategorised(final StTaxTrack track) {
        final var response = submit(track, YesOrNo.YES);

        assertRefused(response);
        assertThat(response.getErrors()).first().asString().contains("Change track");
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> submit(
        final StTaxTrack track, final YesOrNo miscategorised) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getCategorisation().setTrack(track);
        data.getStatementOfCase().setSaysMiscategorised(miscategorised);
        return event.aboutToSubmit(caseIn(AwaitingStatementOfCase, data), caseIn(AwaitingStatementOfCase, data));
    }
}
