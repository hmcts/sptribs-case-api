package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseKind;
import uk.gov.hmcts.sptribs.tax.model.StTaxPreAcceptanceOutcome;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTaxType;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Accepted;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Received;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Returned;

class StTaxPreAcceptanceCheckTest {

    private final StTaxPreAcceptanceCheck event = new StTaxPreAcceptanceCheck();

    @Test
    void shouldAcceptACompleteDirectTaxAppeal() {
        assertMovesTo(submit(completeAppeal()), Accepted);
    }

    @Test
    void shouldAcceptALateAppealThatGivesReasons() {
        final StTaxCaseData data = completeAppeal();
        data.getPreAcceptance().setInTime(YesOrNo.NO);
        data.getPreAcceptance().setLateReasonsProvided(YesOrNo.YES);

        assertMovesTo(submit(data), Accepted);
    }

    @Test
    void shouldRefuseToAcceptALateAppealWithNoReasons() {
        final StTaxCaseData data = completeAppeal();
        data.getPreAcceptance().setInTime(YesOrNo.NO);
        data.getPreAcceptance().setLateReasonsProvided(YesOrNo.NO);

        final var response = submit(data);

        assertRefused(response);
        assertThat(response.getErrors()).hasSize(1).first().asString().contains("late");
    }

    @Test
    void shouldRefuseToAcceptWithoutTheDecisionAttached() {
        final StTaxCaseData data = completeAppeal();
        data.getPreAcceptance().setDecisionAttached(YesOrNo.NO);

        assertRefused(submit(data));
    }

    @Test
    void shouldNotAskForTheDecisionOnAnApplication() {
        final StTaxCaseData data = completeAppeal();
        data.getAppeal().setCaseKind(StTaxCaseKind.APPLICATION);
        data.getPreAcceptance().setDecisionAttached(YesOrNo.NO);

        assertMovesTo(submit(data), Accepted);
    }

    @Test
    void shouldRefuseToAcceptWhenTheRepresentativeIsNotProperlyAppointed() {
        final StTaxCaseData data = completeAppeal();
        data.getPreAcceptance().setRepProperlyAppointed(YesOrNo.NO);

        assertRefused(submit(data));
    }

    @Test
    void shouldRefuseToAcceptWhenHardshipOnIndirectTaxIsNotDealtWith() {
        final StTaxCaseData data = completeAppeal();
        data.getAppeal().setTaxType(StTaxTaxType.INDIRECT);
        data.getPreAcceptance().setHardshipDealtWith(YesOrNo.NO);

        assertRefused(submit(data));
    }

    @Test
    void shouldAcceptIndirectTaxWhenHardshipIsDealtWith() {
        final StTaxCaseData data = completeAppeal();
        data.getAppeal().setTaxType(StTaxTaxType.INDIRECT);
        data.getPreAcceptance().setHardshipDealtWith(YesOrNo.YES);

        assertMovesTo(submit(data), Accepted);
    }

    @Test
    void shouldReportEveryProblemTogether() {
        final StTaxCaseData data = completeAppeal();
        data.getPreAcceptance().setDecisionAttached(YesOrNo.NO);
        data.getPreAcceptance().setInTime(YesOrNo.NO);

        assertThat(submit(data).getErrors()).hasSize(2);
    }

    @Test
    void shouldReturnAnIncompleteAppealWithWhatIsMissing() {
        final StTaxCaseData data = completeAppeal();
        data.getPreAcceptance().setDecisionAttached(YesOrNo.NO);
        data.getPreAcceptance().setOutcome(StTaxPreAcceptanceOutcome.RETURN);
        data.getPreAcceptance().setMissingInformation("The decision letter");

        assertMovesTo(submit(data), Returned);
    }

    @Test
    void shouldRefuseToReturnWithoutSayingWhatIsMissing() {
        final StTaxCaseData data = completeAppeal();
        data.getPreAcceptance().setOutcome(StTaxPreAcceptanceOutcome.RETURN);

        assertRefused(submit(data));
    }

    @Test
    void shouldRefuseWhenNoOutcomeIsChosen() {
        final StTaxCaseData data = completeAppeal();
        data.getPreAcceptance().setOutcome(null);

        assertRefused(submit(data));
    }

    private static StTaxCaseData completeAppeal() {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getAppeal().setCaseKind(StTaxCaseKind.APPEAL);
        data.getAppeal().setTaxType(StTaxTaxType.DIRECT);
        data.getPreAcceptance().setDecisionAttached(YesOrNo.YES);
        data.getPreAcceptance().setInTime(YesOrNo.YES);
        data.getPreAcceptance().setOutcome(StTaxPreAcceptanceOutcome.ACCEPT);
        return data;
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> submit(final StTaxCaseData data) {
        return event.aboutToSubmit(caseIn(Received, data), caseIn(Received, data));
    }
}
