package uk.gov.hmcts.sptribs.caseworker.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.ciccase.model.access.Permissions;
import uk.gov.hmcts.sptribs.common.config.AppsConfig;
import uk.gov.hmcts.sptribs.constants.CommonConstants;
import uk.gov.hmcts.sptribs.util.AppsUtil;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_UPDATE_LANGUAGE_PREFERENCE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_WA_CONFIG_USER;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.createCaseDataConfigBuilder;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.getEventsFrom;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.CASE_DATA_CIC_ID;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;

@ExtendWith(MockitoExtension.class)
public class CaseworkerUpdateLanguagePreferenceTest {

    final ConfigBuilderImpl<CaseData, State, UserRole> configBuilder = createCaseDataConfigBuilder();

    @InjectMocks
    private CaseworkerUpdateLanguagePreference caseworkerUpdateLanguagePreference;

    @Mock
    private AppsConfig appsConfig;

    @Test
    void shouldAddPublishToCamundaWhenWAIsEnabled() {
        AppsConfig.AppsDetails cicAppDetail = new AppsConfig.AppsDetails();
        cicAppDetail.setCaseType(CommonConstants.ST_CIC_CASE_TYPE);
        cicAppDetail.setJurisdiction(CommonConstants.ST_CIC_JURISDICTION);
        cicAppDetail.setCaseTypeOfApplication(List.of(CASE_DATA_CIC_ID));
        final AppsConfig.EventsConfig eventsConfig = new AppsConfig.EventsConfig();
        eventsConfig.setSubmitEvent(CASEWORKER_UPDATE_LANGUAGE_PREFERENCE);

        cicAppDetail.setEventIds(eventsConfig);

        when(appsConfig.getApps()).thenReturn(List.of(cicAppDetail));

        caseworkerUpdateLanguagePreference.configure(configBuilder);

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::getId)
            .contains(AppsUtil.getExactAppsDetailsByCaseType(appsConfig, CommonConstants.ST_CIC_CASE_TYPE).getEventIds()
                .getSubmitEvent());

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::isPublishToCamunda)
            .contains(true);

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::getGrants)
            .extracting(map -> map.containsKey(ST_CIC_WA_CONFIG_USER))
            .contains(true);

        assertThat(getEventsFrom(configBuilder).values())
            .extracting(Event::getGrants)
            .extracting(map -> map.get(ST_CIC_WA_CONFIG_USER))
            .contains(Permissions.CREATE_READ_UPDATE);
    }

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
        assertThat(response.getErrors().size()).isEqualTo(1);
        assertThat(response.getErrors().getFirst()).isEqualTo("Error selecting language preference");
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
