package uk.gov.hmcts.sptribs.systemupdate.schedule.migration;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;
import uk.gov.hmcts.sptribs.IntegrationTestBase;
import uk.gov.hmcts.sptribs.ciccase.model.OrderTemplate;
import uk.gov.hmcts.sptribs.common.repositories.CaseDataRepository;
import uk.gov.hmcts.sptribs.common.repositories.model.CicaCaseEntity;
import uk.gov.hmcts.sptribs.idam.CICUser;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.manager.CaseDataITManager;
import uk.gov.hmcts.sptribs.systemupdate.service.Rule27MigrationRepository;
import uk.gov.hmcts.sptribs.systemupdate.service.ScheduledTaskRunner;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.testutil.IdamWireMock.stubForIdamDetails;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SYSTEM_USER_USER_ID;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_AUTHORIZATION_TOKEN;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_SERVICE_AUTH_TOKEN;

@TestPropertySource(properties = {
    "ccd.decentralised-runtime.system-user.id=00000000-0000-0000-0000-000000000000",
    "ccd.decentralised-runtime.system-user.username=case-service-system",
    "ccd.decentralised-runtime.system-user.first-name=Case Service",
    "ccd.decentralised-runtime.system-user.last-name=System",
    "feature.migrate-rule-27-orders-task.enabled=true"
})
@AutoConfigureMockMvc
public class SystemMigrateRule27OrdersTaskIT extends IntegrationTestBase {
    private static final String TASK_NAME = "SystemMigrateRule27OrdersTask";
    private static final long SELECTED_REFERENCE = 123L;

    @Autowired
    private SystemMigrateRule27OrdersTask task;

    @Autowired
    private ScheduledTaskRunner taskRunner;

    @Autowired
    private Rule27MigrationRepository rule27MigrationRepository;

    @Autowired
    private CaseDataRepository caseDataRepository;

    @Autowired
    private CaseDataITManager caseDataITManager;

    @Autowired
    private NamedParameterJdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IdamService idamService;

    @MockitoBean
    private AuthTokenGenerator authTokenGenerator;

    @Test
    void shouldReplaceRule27OrderTemplatesWithGeneralDirectionsOrderTemplates() {
        final CICUser user = new CICUser(
            TEST_AUTHORIZATION_TOKEN,
            UserInfo.builder()
                .uid(SYSTEM_USER_USER_ID)
                .roles(List.of("caseworker-st_cic", "caseworker-sptribs-systemupdate"))
                .build()
        );

        stubForIdamDetails(TEST_AUTHORIZATION_TOKEN, SYSTEM_USER_USER_ID, "caseworker-sptribs-systemupdate");
        when(authTokenGenerator.generate()).thenReturn(TEST_SERVICE_AUTH_TOKEN);
        when(idamService.retrieveSystemUpdateUserDetails()).thenReturn(user);

        caseDataITManager.addCaseData(SELECTED_REFERENCE, "Case management", """
            {"cicCaseApplicantEmailAddress": "testApplicant@example.com",
            "orderContentOrderTemplate": "CIC3_Rule_27",
            "orderContentMainContent": "Some content",
            "orderContentOrderSignature": "Judge",
            "cicCaseDraftOrderCICList": [{
              "id": "1",
              "value": {
                "templateGeneratedDocument": {
                  "document_url": "http://dm-store.service.core-compute.internal/documents/6bcdb209-ba65-4f31-a12a-5abbdf250fb6",
                  "document_filename": "DRAFT :Order--[Subject AutoTesting]--09-05-2024 09:04:04.pdf",
                  "document_binary_url": "http://dm-store.service.core-compute.internal/documents/6bcdb209-ba65-4f31-a12a-5abbdf250fb6/binary",
                  "category_id": "TD"
                },
                "orderContentOrderTemplate": "CIC3_Rule_27",
                "orderContentMainContent": "Lorem ipsum main content",
                "orderContentOrderSignature": "Lorem ipsum signature"
              }
            }],
            "cicCaseOrderList": [{
                "id": "1",
                "value": {
                  "draftOrder": {
                    "templateGeneratedDocument": {
                      "document_url": "http://dm-store.service.core-compute.internal/documents/e58a6e2b-9fdf-45ba-975f-6bcd59c71344",
                      "document_filename": "SENT :Order--[Subject AutoTesting]--29-05-2024 13:36:27.pdf",
                      "document_binary_url": "http://dm-store.service.core-compute.internal/documents/e58a6e2b-9fdf-45ba-975f-6bcd59c71344/binary",
                      "category_id": "TD"
                    },
                    "orderContentOrderTemplate": "CIC3_Rule_27",
                    "orderContentMainContent": "",
                    "orderContentOrderSignature": "Lorem ipsum signature 1"
                  }
                }
            }],
            "cicCaseRemovedDraftList": [{
              "id": "1",
              "value": {
                "templateGeneratedDocument": {
                  "url": "test/documents/a57d1138-1f8d-4aeb-b5ad-3681aba68747",
                  "filename": "Order--[test]--24-02-2026 15:47:25.pdf",
                  "binaryUrl": "test",
                  "categoryId": "TD"
                },
                "orderContentOrderTemplate": "CIC3_Rule_27",
                "orderContentMainContent": "test",
                "orderContentOrderSignature": "test"
              }
            }]
            }
            """);

        taskRunner.run(TASK_NAME);

        assertThat(caseDataRepository.checkCaseExists("123")).isTrue();

        Optional<CicaCaseEntity> result =
            caseDataRepository.findCase("123", "testApplicant@example.com");

        assertThat(result).isPresent();

        assertThat(result.get().getData().toString()).doesNotContain("CIC3_Rule_27");

        assertThat(result.get().getData().get("cicCaseDraftOrderCICList").get(0)
            .get("value").get("orderContentOrderTemplate").asText())
            .isEqualTo(OrderTemplate.CIC6_GENERAL_DIRECTIONS.getId());
        assertThat(result.get().getData().get("cicCaseOrderList").get(0)
            .get("value").get("draftOrder").get("orderContentOrderTemplate").asText())
            .isEqualTo(OrderTemplate.CIC6_GENERAL_DIRECTIONS.getId());
        assertThat(result.get().getData().get("cicCaseRemovedDraftList").get(0)
            .get("value").get("orderContentOrderTemplate").asText())
            .isEqualTo(OrderTemplate.CIC6_GENERAL_DIRECTIONS.getId());
    }

}
