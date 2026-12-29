package uk.gov.hmcts.sptribs.caseworker;

import io.restassured.response.Response;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import uk.gov.hmcts.sptribs.testutil.FunctionalTestSuite;

import java.io.IOException;
import java.sql.SQLException;
import java.util.Map;

import static net.javacrumbs.jsonunit.assertj.JsonAssertions.assertThatJson;
import static net.javacrumbs.jsonunit.assertj.JsonAssertions.json;
import static net.javacrumbs.jsonunit.core.Option.IGNORING_EXTRA_FIELDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.OK;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_UPDATE_LANGUAGE_PREFERENCE;
import static uk.gov.hmcts.sptribs.testutil.CaseDataUtil.caseData;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ABOUT_TO_SUBMIT_URL;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SUBMITTED_URL;
import static uk.gov.hmcts.sptribs.testutil.TestResourceUtil.expectedResponse;

@SpringBootTest
public class CaseworkerUpdateLanguagePreferenceFT extends FunctionalTestSuite {

    private static final String CY_ABOUT_TO_SUBMIT_RESPONSE =
            "classpath:responses/response-caseworker-update-language-preference-cy-about-to-submit.json";
    private static final String EN_ABOUT_TO_SUBMIT_RESPONSE =
            "classpath:responses/response-caseworker-update-language-preference-en-about-to-submit.json";

    private static final String CY_ABOUT_TO_SUBMIT_AND_SUBMITTED_REQUEST =
            "classpath:request/casedata/ccd-callback-casedata-caseworker-update-language-preference-cy-submitted.json";
    private static final String EN_ABOUT_TO_SUBMIT_AND_SUBMITTED_REQUEST =
            "classpath:request/casedata/ccd-callback-casedata-caseworker-update-language-preference-en-submitted.json";

    private static final String CONFIRMATION_HEADER = "$.confirmation_header";

    @Test
    public void shouldUpdateCyLanguagePreferenceOnAboutToSubmit() throws IOException, SQLException {
        final Map<String, Object> caseData = caseData(CY_ABOUT_TO_SUBMIT_AND_SUBMITTED_REQUEST);

        final Response response = triggerCallback(
            caseData, CASEWORKER_UPDATE_LANGUAGE_PREFERENCE, ABOUT_TO_SUBMIT_URL, false
        );

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
                .when(IGNORING_EXTRA_FIELDS)
                .isEqualTo(json(expectedResponse(CY_ABOUT_TO_SUBMIT_RESPONSE)));
    }

    @Test
    public void shouldUpdateEnLanguagePreferenceOnAboutToSubmit() throws IOException, SQLException {
        final Map<String, Object> caseData = caseData(EN_ABOUT_TO_SUBMIT_AND_SUBMITTED_REQUEST);

        final Response response = triggerCallback(
                caseData, CASEWORKER_UPDATE_LANGUAGE_PREFERENCE, ABOUT_TO_SUBMIT_URL, false
        );

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
                .when(IGNORING_EXTRA_FIELDS)
                .isEqualTo(json(expectedResponse(EN_ABOUT_TO_SUBMIT_RESPONSE)));
    }

    @Test
    public void shouldUpdateConfirmationHeaderWithCyAndEnPreferenceOnSubmitted() throws IOException, SQLException {
        final Map<String, Object> caseData = caseData(CY_ABOUT_TO_SUBMIT_AND_SUBMITTED_REQUEST);

        final Response response = triggerCallback(
                caseData, CASEWORKER_UPDATE_LANGUAGE_PREFERENCE, SUBMITTED_URL, false
        );

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
                .inPath(CONFIRMATION_HEADER)
                .isEqualTo("# Language preference updated to Welsh and English");
    }

    @Test
    public void shouldUpdateConfirmationHeaderWithEnPreferenceOnSubmitted() throws IOException, SQLException {
        final Map<String, Object> caseData = caseData(EN_ABOUT_TO_SUBMIT_AND_SUBMITTED_REQUEST);

        final Response response = triggerCallback(
                caseData, CASEWORKER_UPDATE_LANGUAGE_PREFERENCE, SUBMITTED_URL, false
        );

        assertThat(response.getStatusCode()).isEqualTo(OK.value());
        assertThatJson(response.asString())
                .inPath(CONFIRMATION_HEADER)
                .isEqualTo("# Language preference updated to English");
    }

}
