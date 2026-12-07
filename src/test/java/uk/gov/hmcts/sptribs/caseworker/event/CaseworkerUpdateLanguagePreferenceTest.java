package uk.gov.hmcts.sptribs.caseworker.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;

import uk.gov.hmcts.ccd.sdk.type.YesOrNo;

import static org.assertj.core.api.Assertions.assertThat;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;

@ExtendWith(MockitoExtension.class)
public class CaseworkerUpdateLanguagePreferenceTest {

    @InjectMocks
    private CaseworkerUpdateLanguagePreference caseworkerUpdateLanguagePreference;

    @Test
    void shouldUpdateCyLanguagePreferenceOnAboutToSubmit() {
        //Given
        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.YES);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        //When
        final AboutToStartOrSubmitResponse<CaseData, State> response =
                caseworkerUpdateLanguagePreference.aboutToSubmit(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        //Then
        assertThat(response.getData().getCyLanguagePreference()).isEqualTo(YesOrNo.YES);
        assertThat(response.getEventMetadata().getSummary())
            .isEqualTo("Welsh and English language preference selected");
    }

    @Test
    void shouldUpdateEnLanguagePreferenceOnAboutToSubmit() {
        //Given
        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.NO);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        //When
        final AboutToStartOrSubmitResponse<CaseData, State> response =
                caseworkerUpdateLanguagePreference.aboutToSubmit(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        //Then
        assertThat(response.getData().getCyLanguagePreference()).isEqualTo(YesOrNo.NO);
        assertThat(response.getEventMetadata().getSummary()).isEqualTo("English language preference selected");
    }

    @Test
    void shouldLogErrorInSummaryOnAboutToSubmit() {
        //Given
        final CaseData caseData = caseData();

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        //When
        final AboutToStartOrSubmitResponse<CaseData, State> response =
                caseworkerUpdateLanguagePreference.aboutToSubmit(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        //Then
        assertThat(response.getEventMetadata().getSummary()).isEqualTo("Error selecting language preference");
    }

    @Test
    void shouldUpdateConfirmationHeaderWithCyAndEnPreferenceOnSubmitted() {
        //Given
        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.YES);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        //When
        final SubmittedCallbackResponse response =
                caseworkerUpdateLanguagePreference.submitted(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        //Then
        assertThat(response.getConfirmationHeader())
            .isEqualTo("# Language preference updated to Welsh and English");
    }

    @Test
    void shouldUpdateConfirmationHeaderWithEnPreferenceOnSubmitted() {
        //Given
        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.NO);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        //When
        final SubmittedCallbackResponse response =
                caseworkerUpdateLanguagePreference.submitted(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        //Then
        assertThat(response.getConfirmationHeader()).isEqualTo("# Language preference updated to English");
    }

    @Test
    void shouldDisplayErrorMessageInConfirmationHeaderOnSubmitted() {
        //Given
        final CaseData caseData = caseData();

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        //When
        final SubmittedCallbackResponse response =
                caseworkerUpdateLanguagePreference.submitted(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        //Then
        assertThat(response.getConfirmationHeader()).isEqualTo("# Error selecting language preference");
    }
}
