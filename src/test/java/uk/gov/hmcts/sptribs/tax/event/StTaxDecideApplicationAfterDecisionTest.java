package uk.gov.hmcts.sptribs.tax.event;

import org.junit.jupiter.api.Test;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxPostDecisionKind;
import uk.gov.hmcts.sptribs.tax.model.StTaxPostDecisionOutcome;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.tax.StTaxCallbackTestUtil.caseIn;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertMovesTo;
import static uk.gov.hmcts.sptribs.tax.StTaxEventTestData.assertRefused;
import static uk.gov.hmcts.sptribs.tax.model.StTaxDisposal.PTA_REFUSED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxDisposal.TRANSFERRED_TO_UPPER_TRIBUNAL;
import static uk.gov.hmcts.sptribs.tax.model.StTaxPostDecisionKind.PERMISSION_TO_APPEAL;
import static uk.gov.hmcts.sptribs.tax.model.StTaxPostDecisionKind.SET_ASIDE;
import static uk.gov.hmcts.sptribs.tax.model.StTaxPostDecisionOutcome.GRANTED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxPostDecisionOutcome.REFUSED;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Closed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Decided;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.PermissionToAppeal;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

class StTaxDecideApplicationAfterDecisionTest {

    private final StTaxDecideApplicationAfterDecision event = new StTaxDecideApplicationAfterDecision();

    @Test
    void shouldRelistACaseWhoseDecisionIsSetAside() {
        assertMovesTo(submit(SET_ASIDE, GRANTED), ReadyToList);
    }

    @Test
    void shouldLeaveTheDecisionStandingWhenSettingAsideIsRefused() {
        assertMovesTo(submit(SET_ASIDE, REFUSED), Decided);
    }

    @Test
    void shouldTransferToTheUpperTribunalWhenPermissionIsGranted() {
        final var response = submit(PERMISSION_TO_APPEAL, GRANTED);

        assertMovesTo(response, Closed);
        assertThat(response.getData().getClosure().getDisposalType()).isEqualTo(TRANSFERRED_TO_UPPER_TRIBUNAL);
    }

    @Test
    void shouldCloseWhenPermissionIsRefused() {
        final var response = submit(PERMISSION_TO_APPEAL, REFUSED);

        assertMovesTo(response, Closed);
        assertThat(response.getData().getClosure().getDisposalType()).isEqualTo(PTA_REFUSED);
    }

    @Test
    void shouldRefuseWithoutAKindOrAnOutcome() {
        assertRefused(submit(null, GRANTED));
        assertRefused(submit(SET_ASIDE, null));
    }

    private AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> submit(
        final StTaxPostDecisionKind kind, final StTaxPostDecisionOutcome outcome) {
        final StTaxCaseData data = StTaxCaseData.builder().build();
        data.getPostDecision().setKind(kind);
        data.getPostDecision().setOutcome(outcome);
        return event.aboutToSubmit(caseIn(PermissionToAppeal, data), caseIn(PermissionToAppeal, data));
    }
}
