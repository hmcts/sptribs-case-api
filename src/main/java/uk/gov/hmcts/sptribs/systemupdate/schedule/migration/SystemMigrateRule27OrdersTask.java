package uk.gov.hmcts.sptribs.systemupdate.schedule.migration;

import io.netty.util.internal.StringUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.sptribs.idam.CICUser;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.systemupdate.service.CcdManagementException;
import uk.gov.hmcts.sptribs.systemupdate.service.CcdUpdateService;
import uk.gov.hmcts.sptribs.systemupdate.service.Rule27MigrationRepository;
import uk.gov.hmcts.sptribs.systemupdate.service.Rule27MigrationRepositoryException;

import java.util.ArrayList;
import java.util.List;

import static uk.gov.hmcts.sptribs.systemupdate.event.SystemMigrateRule27Orders.SYSTEM_MIGRATE_RULE_27_ORDERS;

@RequiredArgsConstructor
@Component
@Slf4j
public class SystemMigrateRule27OrdersTask implements Runnable {

    private final AuthTokenGenerator authTokenGenerator;

    private final Rule27MigrationRepository rule27MigrationRepository;

    private final CcdUpdateService ccdUpdateService;

    private final IdamService idamService;

    @Value("${feature.migrate-rule-27-orders-task.enabled}")
    private boolean migrateRule27OrdersTaskEnabled;

    @Value("${feature.migrate-rule-27-orders-task.caseReference}")
    private String migrateRule27OrdersTestCaseReference;

    @Override
    public void run() {
        if (migrateRule27OrdersTaskEnabled) {
            final CICUser user = idamService.retrieveSystemUpdateUserDetails();
            final String serviceAuth = authTokenGenerator.generate();

            log.info("User name: {}", user.getUserInfo().getSub());
            log.info("User roles: {}", String.join(",", user.getUserInfo().getRoles()));

            final List<Long> caseIdsToUpdate = new ArrayList<>();
            try {
                if (!StringUtil.isNullOrEmpty(migrateRule27OrdersTestCaseReference)) {
                    Long caseIdToUpdate = Long.valueOf(migrateRule27OrdersTestCaseReference);
                    caseIdsToUpdate.add(caseIdToUpdate);
                } else {
                    caseIdsToUpdate.addAll(rule27MigrationRepository.getAppealNumbersWithRule27OrderTemplates());
                }
            } catch (final RuntimeException e) {
                log.error("System migrate rule 27 orders task stopped after search error", e);
            }

            if (caseIdsToUpdate.isEmpty()) {
                log.info("Nothing to update");
                return;
            }
            log.info("Cases:{}", caseIdsToUpdate.size());
            for (final Long caseId : caseIdsToUpdate) {
                updateRule27ToGeneralDirectionsOrderTemplate(caseId);
                //triggerSystemMigrateRule27OrdersEvent(user, serviceAuth, caseId);
            }

            log.info("System migrate rule 27 orders task complete.");

        }
    }

    private void updateRule27ToGeneralDirectionsOrderTemplate(Long caseId) {
        try {
            boolean updateSuccessful = rule27MigrationRepository.updateRule27OrderTemplateToGeneralDirectionsOrderTemplate(caseId);
            if (updateSuccessful) {
                log.info("Successfully updated Rule 27 order template to General Directions order template for case ID: {}", caseId);
            } else {
                log.warn("No Rule 27 order template found for case ID: {}", caseId);
            }
        } catch (Rule27MigrationRepositoryException e) {
            log.error("Failed to update Rule 27 order template to General Directions order template for case ID: {}", caseId, e);
        }
    }

    private void triggerSystemMigrateRule27OrdersEvent(CICUser user, String serviceAuth, Long caseId) {
        try {
            log.info("Running {} event for Case {}", SYSTEM_MIGRATE_RULE_27_ORDERS, caseId);

            ccdUpdateService.submitEvent(caseId, SYSTEM_MIGRATE_RULE_27_ORDERS, user, serviceAuth);

        } catch (final CcdManagementException e) {
            log.error("Submit event failed for case id: {}, continuing to next case", caseId);
        } catch (final IllegalArgumentException e) {
            log.error("Deserialization failed for case id: {}, continuing to next case", caseId);
        }
    }
}
