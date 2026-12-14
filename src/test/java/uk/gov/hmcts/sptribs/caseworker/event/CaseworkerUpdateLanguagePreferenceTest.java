package uk.gov.hmcts.sptribs.caseworker.event;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.ConfigBuilderImpl;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.Event;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.FlagDetail;
import uk.gov.hmcts.ccd.sdk.type.Flags;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.ciccase.model.access.Permissions;
import uk.gov.hmcts.sptribs.common.config.AppsConfig;
import uk.gov.hmcts.sptribs.constants.CommonConstants;
import uk.gov.hmcts.sptribs.util.AppsUtil;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.caseworker.util.CaseFlagsUtil.ACTIVE_STATUS;
import static uk.gov.hmcts.sptribs.caseworker.util.CaseFlagsUtil.WELSH_FLAG_CODE;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_UPDATE_LANGUAGE_PREFERENCE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_WA_CONFIG_USER;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.createCaseDataConfigBuilder;
import static uk.gov.hmcts.sptribs.testutil.ConfigTestUtil.getEventsFrom;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.CASE_DATA_CIC_ID;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;

@ExtendWith(MockitoExtension.class)
public class CaseworkerUpdateLanguagePreferenceTest {

    private static final String INACTIVE_STATUS = "Inactive";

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

    @ParameterizedTest(name = "{0}")
    @MethodSource("aboutToSubmitWelshFlagCases")
    void shouldHandleWelshFlagHappyPathOnAboutToSubmit(String scenario,
                                                       String existingFlagStatus,
                                                       YesOrNo preference,
                                                       int expectedWelshFlagCount,
                                                       String expectedWelshFlagStatus) {
        // Setup
        final CaseDetails<CaseData, State> beforeCaseDetails = new CaseDetails<>();
        beforeCaseDetails.setData(caseData());
        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData());

        updatedCaseDetails.getData().setCyLanguagePreference(preference);
        final Flags existingFlags = Flags.builder().details(
            List.of(
                ListValue.<FlagDetail>builder().id("foo").value(FlagDetail.builder().flagCode("CF0014").status(existingFlagStatus).build()
            ).build())
        ).build();
        if (existingFlagStatus != null) {
            beforeCaseDetails.getData().setCaseFlags(existingFlags);
            updatedCaseDetails.getData().setCaseFlags(existingFlags);
        }

        // Execute the method under test
        final AboutToStartOrSubmitResponse<CaseData, State> response =
            caseworkerUpdateLanguagePreference.aboutToSubmit(updatedCaseDetails, beforeCaseDetails);

        // Verify the results
        Flags flags = response.getData().getCaseFlags();
        List<ListValue<FlagDetail>> flagDetails = flags != null ? flags.getDetails() : new ArrayList<>();
        assertThat(flagDetails).hasSize(expectedWelshFlagCount);
        if (expectedWelshFlagCount > 0) {
            assertThat(flagDetails.getFirst().getValue().getStatus()).isEqualTo(expectedWelshFlagStatus);
        }
    }

    @Test
    void shouldUpdateConfirmationHeaderWithCyAndEnPreferenceOnSubmitted() {
        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.YES);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        final SubmittedCallbackResponse response =
            caseworkerUpdateLanguagePreference.submitted(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        assertThat(response.getConfirmationHeader())
            .isEqualTo("# Language preference updated to Welsh and English");
    }

    @Test
    void shouldUpdateConfirmationHeaderWithEnPreferenceOnSubmitted() {
        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.NO);

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        final SubmittedCallbackResponse response =
            caseworkerUpdateLanguagePreference.submitted(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        assertThat(response.getConfirmationHeader()).isEqualTo("# Language preference updated to English");
    }

    @Test
    void shouldDisplayErrorMessageInConfirmationHeaderOnSubmitted() {
        final CaseData caseData = caseData();

        final CaseDetails<CaseData, State> updatedCaseDetails = new CaseDetails<>();
        updatedCaseDetails.setData(caseData);

        final SubmittedCallbackResponse response =
            caseworkerUpdateLanguagePreference.submitted(updatedCaseDetails, CaseDetails.<CaseData, State>builder().build());

        assertThat(response.getConfirmationHeader()).isEqualTo("# Error selecting language preference");
    }

    private static Stream<org.junit.jupiter.params.provider.Arguments> aboutToSubmitWelshFlagCases() {
        return Stream.of(
            org.junit.jupiter.params.provider.Arguments.of(
                "No existing Welsh flag + preference YES => creates active Welsh flag",
                null,
                YesOrNo.YES,
                1,
                ACTIVE_STATUS
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                "No existing Welsh flag + preference NO => no Welsh flag",
                null,
                YesOrNo.NO,
                0,
                null
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                "Existing Welsh flag + preference YES => Welsh flag active",
                INACTIVE_STATUS,
                YesOrNo.YES,
                1,
                ACTIVE_STATUS
            ),
            org.junit.jupiter.params.provider.Arguments.of(
                "Existing Welsh flag + preference NO => Welsh flag inactive",
                ACTIVE_STATUS,
                YesOrNo.NO,
                1,
                INACTIVE_STATUS
            )
        );
    }

    private static ListValue<FlagDetail> buildWelshFlag(String status, String id) {
        FlagDetail flagDetail = FlagDetail.builder()
            .name("Welsh forms and communications")
            .nameCy("Ffurflenni a chyfathrebiadau Cymraeg")
            .flagCode(WELSH_FLAG_CODE)
            .status(status)
            .flagComment("Applied Welsh language")
            .hearingRelevant(YesOrNo.YES)
            .availableExternally(YesOrNo.NO)
            .dateTimeCreated(LocalDateTime.now())
            .build();

        flagDetail.setPath(List.of(ListValue.<String>builder()
            .id(UUID.randomUUID().toString())
            .value("Case")
            .build()));

        return ListValue.<FlagDetail>builder().id(id).value(flagDetail).build();
    }
}
