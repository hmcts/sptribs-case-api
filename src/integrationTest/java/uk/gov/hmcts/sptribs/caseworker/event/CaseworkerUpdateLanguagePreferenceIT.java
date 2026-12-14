package uk.gov.hmcts.sptribs.caseworker.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.test.web.servlet.MockMvc;
import uk.gov.hmcts.ccd.sdk.type.FlagDetail;
import uk.gov.hmcts.ccd.sdk.type.Flags;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;
import uk.gov.hmcts.sptribs.IntegrationTestBase;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.common.config.WebMvcConfig;
import uk.gov.hmcts.sptribs.idam.CICUser;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.testutil.IdamWireMock;

import java.util.List;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.json;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_UPDATE_LANGUAGE_PREFERENCE;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ABOUT_TO_SUBMIT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.AUTHORIZATION;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SERVICE_AUTHORIZATION;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SUBMITTED_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_AUTHORIZATION_TOKEN;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.callbackRequest;
import static uk.gov.hmcts.sptribs.testutil.TestDataHelper.caseData;

@ExtendWith(SpringExtension.class)
@AutoConfigureMockMvc
@ContextConfiguration(initializers = {IdamWireMock.PropertiesInitializer.class})
public class CaseworkerUpdateLanguagePreferenceIT extends IntegrationTestBase {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IdamService idamService;

    @MockitoBean
    private WebMvcConfig webMvcConfig;

    @BeforeAll
    static void setUp() {
        IdamWireMock.start();
    }

    @AfterAll
    static void tearDown() {
        IdamWireMock.stopAndReset();
    }

    private static final String CY_ABOUT_TO_SUBMIT_AND_SUBMITTED_RESPONSE = """
        {
            data: {
                cyLanguagePreference: "Yes",
                caseFlags: {details: [{value: {flagCode: "CF0014", status: "Active"}}]}
            }
        }
        """;
    private static final String EN_ABOUT_TO_SUBMIT_AND_SUBMITTED_RESPONSE = """
        {
            data: {
                cyLanguagePreference: "No",
                caseFlags: {details: [{value: {flagCode: "CF0014", status: "Inactive"}}]}
            }
        }
        """;

    private static final String CONFIRMATION_HEADER = "$.confirmation_header";

    @Test
    void shouldUpdateCyLanguagePreferenceOnAboutToSubmit() throws Exception {
        final CICUser user = new CICUser(
            TEST_AUTHORIZATION_TOKEN,
            UserInfo.builder()
                .name("forename Surname")
                .givenName("forename")
                .familyName("Surname")
                .build()
        );

        when(idamService.retrieveUser(eq(TEST_AUTHORIZATION_TOKEN))).thenReturn(user);

        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.YES);

        String response = mockMvc.perform(post(ABOUT_TO_SUBMIT_URL)
            .contentType(APPLICATION_JSON)
            .header(SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .content(objectMapper.writeValueAsString(
                callbackRequest(
                    caseData,
                    CASEWORKER_UPDATE_LANGUAGE_PREFERENCE)))
            .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThatJson(response)
            .when(IGNORING_EXTRA_FIELDS)
            .isEqualTo(json(CY_ABOUT_TO_SUBMIT_AND_SUBMITTED_RESPONSE));
    }

    @Test
    void shouldUpdateEnLanguagePreferenceOnAboutToSubmit() throws Exception {
        final CICUser user = new CICUser(
            TEST_AUTHORIZATION_TOKEN,
            UserInfo.builder()
                .name("forename Surname")
                .givenName("forename")
                .familyName("Surname")
                .build()
        );

        when(idamService.retrieveUser(eq(TEST_AUTHORIZATION_TOKEN))).thenReturn(user);

        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.NO);
        caseData.setCaseFlags(
            Flags.builder().details(
                List.of(ListValue.<FlagDetail>builder().id("foo").value(FlagDetail.builder().flagCode("CF0014").status("Active").build()
                ).build())
            ).build()
        );

        String response = mockMvc.perform(post(ABOUT_TO_SUBMIT_URL)
            .contentType(APPLICATION_JSON)
            .header(SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .content(objectMapper.writeValueAsString(
                callbackRequest(
                    caseData,
                    CASEWORKER_UPDATE_LANGUAGE_PREFERENCE)))
            .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThatJson(response)
            .when(IGNORING_EXTRA_FIELDS)
            .isEqualTo(json(EN_ABOUT_TO_SUBMIT_AND_SUBMITTED_RESPONSE));
    }

    @Test
    void shouldUpdateConfirmationHeaderWithCyAndEnPreferenceOnSubmitted() throws Exception {
        final CICUser user = new CICUser(
            TEST_AUTHORIZATION_TOKEN,
            UserInfo.builder()
                .name("forename Surname")
                .givenName("forename")
                .familyName("Surname")
                .build()
        );

        when(idamService.retrieveUser(eq(TEST_AUTHORIZATION_TOKEN))).thenReturn(user);

        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.YES);

        String response = mockMvc.perform(post(SUBMITTED_URL)
            .contentType(APPLICATION_JSON)
            .header(SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .content(objectMapper.writeValueAsString(
                callbackRequest(
                    caseData,
                    CASEWORKER_UPDATE_LANGUAGE_PREFERENCE)))
            .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThatJson(response)
            .inPath(CONFIRMATION_HEADER)
            .isString()
            .contains("# Language preference updated to Welsh and English");
    }

    @Test
    void shouldUpdateConfirmationHeaderWithEnPreferenceOnSubmitted() throws Exception {
        final CICUser user = new CICUser(
            TEST_AUTHORIZATION_TOKEN,
            UserInfo.builder()
                .name("forename Surname")
                .givenName("forename")
                .familyName("Surname")
                .build()
        );

        when(idamService.retrieveUser(eq(TEST_AUTHORIZATION_TOKEN))).thenReturn(user);

        final CaseData caseData = caseData();
        caseData.setCyLanguagePreference(YesOrNo.NO);

        String response = mockMvc.perform(post(SUBMITTED_URL)
            .contentType(APPLICATION_JSON)
            .header(SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .content(objectMapper.writeValueAsString(
                callbackRequest(
                    caseData,
                    CASEWORKER_UPDATE_LANGUAGE_PREFERENCE)))
            .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThatJson(response)
            .inPath(CONFIRMATION_HEADER)
            .isString()
            .contains("# Language preference updated to English");
    }

    @Test
    void shouldDisplayErrorMessageInConfirmationHeaderOnSubmitted() throws Exception {
        final CICUser user = new CICUser(
            TEST_AUTHORIZATION_TOKEN,
            UserInfo.builder()
                .name("forename Surname")
                .givenName("forename")
                .familyName("Surname")
                .build()
        );

        when(idamService.retrieveUser(eq(TEST_AUTHORIZATION_TOKEN))).thenReturn(user);

        final CaseData caseData = caseData();

        String response = mockMvc.perform(post(SUBMITTED_URL)
            .contentType(APPLICATION_JSON)
            .header(SERVICE_AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .header(AUTHORIZATION, TEST_AUTHORIZATION_TOKEN)
            .content(objectMapper.writeValueAsString(
                callbackRequest(
                    caseData,
                    CASEWORKER_UPDATE_LANGUAGE_PREFERENCE)))
            .accept(APPLICATION_JSON))
            .andExpect(
                status().isOk())
            .andReturn()
            .getResponse()
            .getContentAsString();

        assertThatJson(response)
            .inPath(CONFIRMATION_HEADER)
            .isString()
            .contains("# Error selecting language preference");
    }

}
