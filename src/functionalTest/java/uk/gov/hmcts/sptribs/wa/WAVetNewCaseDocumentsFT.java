package uk.gov.hmcts.sptribs.wa;

import io.restassured.response.Response;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.sptribs.testutil.CcdCaseCreator;
import uk.gov.hmcts.sptribs.testutil.FunctionalTestSuite;
import uk.gov.hmcts.sptribs.testutil.RoleAssignmentService;
import uk.gov.hmcts.sptribs.testutil.TaskManagementService;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ST_CIC_CASE_TYPE;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.ST_CIC_JURISDICTION;
import static uk.gov.hmcts.sptribs.testutil.TestEventConstants.CASEWORKER_CLOSE_THE_CASE;
import static uk.gov.hmcts.sptribs.testutil.TestEventConstants.CASEWORKER_EDIT_CASE;
import static uk.gov.hmcts.sptribs.testutil.TestEventConstants.CASEWORKER_REINSTATE_CASE;

@SpringBootTest
@Slf4j
public class WAVetNewCaseDocumentsFT extends FunctionalTestSuite {

    @Autowired
    private CcdCaseCreator ccdCaseCreator;

    @Autowired
    private TaskManagementService taskManagementService;

    @Autowired
    private RoleAssignmentService roleAssignmentService;

    private static final String TASK_TYPE = "vetNewCaseDocuments";
    private static final List<String> TASK_ROLES = Arrays.asList("regional-centre-admin", "regional-centre-team-leader", "task-supervisor",
        "hearing-centre-admin", "hearing-centre-team-leader", "ctsc", "ctsc-team-leader");
    private static final int DEFAULT_TIMEOUT_SECONDS = 300;
    private static final int DEFAULT_POLL_INTERVAL_SECONDS = 4;

    @Test
    @EnabledIfEnvironmentVariable(named = "WA_FUNCTIONAL_TESTS_ENABLED", matches = "true")
    void shouldInitiateVetNewCaseDocumentsTask() {
        final CaseDetails caseDetails = createAndSubmitCitizenCaseAndGetCaseDetails();
        final long id = caseDetails.getId();
        final String newCaseId = String.valueOf(id);
        final Map<String, Object> caseData = caseDetails.getData();

        log.debug("New case created: " + newCaseId);

        ccdCaseCreator.createInitialStartEventAndSubmit(CASEWORKER_EDIT_CASE, ST_CIC_JURISDICTION, ST_CIC_CASE_TYPE, newCaseId, caseData);

        await()
            .pollInterval(DEFAULT_POLL_INTERVAL_SECONDS, SECONDS)
            .atMost(DEFAULT_TIMEOUT_SECONDS, SECONDS)
            .until(
                () -> {
                    roleAssignmentService.createRoleAssignmentsForWaSeniorCaseworker();

                    Response searchByCaseIdResponseBody =
                        taskManagementService.search(newCaseId, List.of(TASK_TYPE), 1, 200);

                    if (searchByCaseIdResponseBody.asString().isBlank()) {
                        return false;
                    }

                    final List<Map<String, Object>> tasks = searchByCaseIdResponseBody.getBody().path("tasks");
                    final String taskId = searchByCaseIdResponseBody.getBody().path("tasks[0].id");
                    final String taskType = searchByCaseIdResponseBody.getBody().path("tasks[0].type");

                    assertNotNull(tasks);
                    assertThat(tasks).isNotEmpty();
                    assertThat(taskType).isEqualTo(TASK_TYPE);

                    Response retrieveTaskRolePermissionsResponseBody =
                        taskManagementService.retrieveTaskRolePermissions(taskId, 7, 200);

                    if (retrieveTaskRolePermissionsResponseBody.asString().isBlank()) {
                        return false;
                    }

                    final List<Map<String, Object>> roles = retrieveTaskRolePermissionsResponseBody.getBody().path("roles");

                    assertNotNull(roles);
                    assertThat(roles).isNotEmpty();

                    for (Map<String, Object> role : roles) {
                        String roleName = role.get("role_name").toString();
                        assertThat(roleName).isIn(TASK_ROLES);
                    }

                    return true;
                });
    }

    // Note: This test has not been successfully run, because the WA FTs were not working at time of writing.
    // Once it passes, remove this comment.
    @Test
    @EnabledIfEnvironmentVariable(named = "WA_FUNCTIONAL_TESTS_ENABLED", matches = "true")
    void shouldRecreateVetNewCaseDocumentsTaskAfterReinstateToSubmitted() {
        final CaseDetails caseDetails = createAndSubmitCitizenCaseAndGetCaseDetails();
        final long id = caseDetails.getId();
        final String caseId = String.valueOf(id);
        final Map<String, Object> initialCaseData = caseDetails.getData();

        log.debug("New case created: {}", caseId);

        final Map<String, Object> submittedCaseData = ccdCaseCreator.createInitialStartEventAndSubmit(
            CASEWORKER_EDIT_CASE, ST_CIC_JURISDICTION, ST_CIC_CASE_TYPE, caseId, initialCaseData);

        final Map<String, Object> closedCaseData = ccdCaseCreator.createInitialStartEventAndSubmit(
            CASEWORKER_CLOSE_THE_CASE, ST_CIC_JURISDICTION, ST_CIC_CASE_TYPE, caseId, submittedCaseData);

        closedCaseData.put("cicCaseReinstateReason", "caseHadBeenClosedInError");
        closedCaseData.put("cicCaseNotifyPartySubject", List.of("SubjectCIC"));

        ccdCaseCreator.createInitialStartEventAndSubmit(
            CASEWORKER_REINSTATE_CASE, ST_CIC_JURISDICTION, ST_CIC_CASE_TYPE, caseId, closedCaseData);

        await()
            .pollInterval(DEFAULT_POLL_INTERVAL_SECONDS, SECONDS)
            .atMost(DEFAULT_TIMEOUT_SECONDS, SECONDS)
            .until(() -> {
                roleAssignmentService.createRoleAssignmentsForWaSeniorCaseworker();

                final Response searchResponse = taskManagementService.search(caseId, List.of(TASK_TYPE), 2, 200);
                if (searchResponse.asString().isBlank()) {
                    return false;
                }

                // Should see one terminated task and one active task
                final List<Map<String, Object>> tasks = searchResponse.getBody().path("tasks");
                boolean firstIsTerminated = tasks.get(0).get("task_state").equals("terminated");
                final Map<String, Object> terminatedTask = firstIsTerminated ? tasks.get(0) : tasks.get(1);
                final Map<String, Object> activeTask = firstIsTerminated ? tasks.get(1) : tasks.get(0);

                assertThat(terminatedTask.get("task_state")).isEqualTo("terminated");
                assertThat(activeTask.get("task_state")).isEqualTo("unassigned");

                return true;
            });
    }
}
