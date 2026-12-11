package uk.gov.hmcts.sptribs.systemupdate.schedule.migration;


import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.idam.client.models.UserInfo;
import uk.gov.hmcts.sptribs.idam.CICUser;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.systemupdate.service.CcdManagementException;
import uk.gov.hmcts.sptribs.systemupdate.service.CcdUpdateService;
import uk.gov.hmcts.sptribs.systemupdate.service.Rule27MigrationRepository;
import uk.gov.hmcts.sptribs.systemupdate.service.Rule27MigrationRepositoryException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.systemupdate.event.SystemMigrateRule27Orders.SYSTEM_MIGRATE_RULE_27_ORDERS;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SERVICE_AUTHORIZATION;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.SYSTEM_UPDATE_AUTH_TOKEN;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_SYSTEM_UPDATE_USER_EMAIL;

@ExtendWith(MockitoExtension.class)
@Slf4j
class SystemMigrateRule27OrdersTaskTest {

    @InjectMocks
    private SystemMigrateRule27OrdersTask systemMigrateRule27OrdersTask;

    @Mock
    private AuthTokenGenerator authTokenGenerator;

    @Mock
    private Rule27MigrationRepository rule27MigrationRepository;

    @Mock
    private CcdUpdateService ccdUpdateService;

    @Mock
    private IdamService idamService;

    @Nested
    class WhenTaskIsDisabled {
        @BeforeEach
        void setUp() {
            ReflectionTestUtils.setField(systemMigrateRule27OrdersTask,
                "migrateRule27OrdersTaskEnabled", false);
            ReflectionTestUtils.setField(systemMigrateRule27OrdersTask,
                "migrateRule27OrdersTestCaseReference", "");
        }

        @Test
        void shouldDoNothingWhenTaskIsDisabled() {
            ReflectionTestUtils.setField(systemMigrateRule27OrdersTask,
                "migrateRule27OrdersTaskEnabled", false);

            systemMigrateRule27OrdersTask.run();

            verifyNoInteractions(idamService, authTokenGenerator, rule27MigrationRepository, ccdUpdateService);
        }
    }

    @Nested
    class WhenTaskIsEnabled {
        private CICUser user;

        @BeforeEach
        void setUp() {
            user = new CICUser(SYSTEM_UPDATE_AUTH_TOKEN,
                UserInfo.builder().uid("test-id-123").sub(TEST_SYSTEM_UPDATE_USER_EMAIL)
                    .roles(List.of("caseworker")).build());
            when(idamService.retrieveSystemUpdateUserDetails()).thenReturn(user);
            when(authTokenGenerator.generate()).thenReturn(SERVICE_AUTHORIZATION);
            ReflectionTestUtils.setField(systemMigrateRule27OrdersTask, "migrateRule27OrdersTaskEnabled",
                true);
            ReflectionTestUtils.setField(systemMigrateRule27OrdersTask, "migrateRule27OrdersTestCaseReference",
                "");
        }

        @Test
        void shouldDoNothingWhenNoCasesFound() {
            when(rule27MigrationRepository.getAppealNumbersWithRule27OrderTemplates())
                .thenReturn(List.of());

            systemMigrateRule27OrdersTask.run();

            verifyNoInteractions(ccdUpdateService);
        }

        @Test
        void shouldTriggerEventForEachCaseFound() {
            when(rule27MigrationRepository.getAppealNumbersWithRule27OrderTemplates())
                .thenReturn(List.of(111L, 222L, 333L));

            systemMigrateRule27OrdersTask.run();

            verify(ccdUpdateService).submitEvent(111L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
            verify(ccdUpdateService).submitEvent(222L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
            verify(ccdUpdateService).submitEvent(333L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
        }

        @Test
        void shouldUseSingleTestCaseReferenceWhenConfigured() {
            ReflectionTestUtils.setField(systemMigrateRule27OrdersTask, "migrateRule27OrdersTestCaseReference",
                "12345");

            systemMigrateRule27OrdersTask.run();

            verify(ccdUpdateService).submitEvent(12345L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
            verifyNoInteractions(rule27MigrationRepository);
        }

        @Test
        void shouldContinueToNextCaseWhenCcdManagementExceptionThrown() {
            when(rule27MigrationRepository.getAppealNumbersWithRule27OrderTemplates())
                .thenReturn(List.of(111L, 222L, 333L));

            log.info("222L = " + 222L);
            log.info("SYSTEM_MIGRATE_RULE_27_ORDERS = " + SYSTEM_MIGRATE_RULE_27_ORDERS);
            log.info("user = " + user);
            log.info("SERVICE_AUTHORIZATION = " + SERVICE_AUTHORIZATION);

            lenient().doThrow(new CcdManagementException("CCD error", new RuntimeException()))
                .when(ccdUpdateService).submitEvent(222L,
                    SYSTEM_MIGRATE_RULE_27_ORDERS,
                    user,
                    SERVICE_AUTHORIZATION);

            systemMigrateRule27OrdersTask.run();

            verify(ccdUpdateService).submitEvent(111L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
            verify(ccdUpdateService).submitEvent(222L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
            verify(ccdUpdateService).submitEvent(333L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
        }

        @Test
        void shouldContinueToNextCaseWhenIllegalArgumentExceptionThrown() {
            when(rule27MigrationRepository.getAppealNumbersWithRule27OrderTemplates()).thenReturn(List.of(111L, 222L));

            doThrow(new IllegalArgumentException("Deserialization error"))
                .when(ccdUpdateService).submitEvent(eq(111L), any(), any(), any());

            systemMigrateRule27OrdersTask.run();

            verify(ccdUpdateService).submitEvent(111L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
            verify(ccdUpdateService).submitEvent(222L, SYSTEM_MIGRATE_RULE_27_ORDERS, user,
                SERVICE_AUTHORIZATION);
        }

        @Test
        void shouldStopAndLogWhenRepositoryThrowsRuntimeException() {
            when(rule27MigrationRepository.getAppealNumbersWithRule27OrderTemplates())
                .thenThrow(new Rule27MigrationRepositoryException("DB error", new RuntimeException()));

            assertThatNoException().isThrownBy(() -> systemMigrateRule27OrdersTask.run());

            verifyNoInteractions(ccdUpdateService);
        }
    }
}