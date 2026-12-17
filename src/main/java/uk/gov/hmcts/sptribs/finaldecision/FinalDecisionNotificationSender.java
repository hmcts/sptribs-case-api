package uk.gov.hmcts.sptribs.finaldecision;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.notification.dispatcher.CaseFinalDecisionIssuedNotification;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.time.Duration;
import java.util.Optional;

import static uk.gov.hmcts.sptribs.finaldecision.FinalDecisionIssueRepository.DueNotification;

/**
 * Sends the final decision notifications released once a decision's document is ready, as the
 * system user. Each is sent and recorded in its own transaction, holding its row, so instances
 * never send the same one; a failed send is retried with a growing delay, then left as FAILED.
 */
@Component
@Slf4j
@ConditionalOnProperty(name = "final-decision.notifications.enabled", havingValue = "true", matchIfMissing = true)
public class FinalDecisionNotificationSender {

    static final int MAX_ATTEMPTS = 5;

    /** The most sent in one poll, so a backlog does not hold the scheduler thread for long. */
    private static final int BATCH = 20;

    private final FinalDecisionIssueRepository issues;
    private final CaseFinalDecisionIssuedNotification notification;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate transaction;
    private final Duration retryDelay;

    public FinalDecisionNotificationSender(FinalDecisionIssueRepository issues,
                                           CaseFinalDecisionIssuedNotification notification,
                                           ObjectMapper objectMapper,
                                           PlatformTransactionManager transactionManager,
                                           @Value("${final-decision.notifications.retry-delay:PT1M}") Duration retryDelay) {
        this.issues = issues;
        this.notification = notification;
        this.objectMapper = objectMapper;
        this.transaction = new TransactionTemplate(transactionManager);
        this.retryDelay = retryDelay;
    }

    @Scheduled(fixedDelayString = "${final-decision.notifications.poll-delay:PT5S}")
    public void sendDue() {
        for (int i = 0; i < BATCH; i++) {
            Boolean sent = transaction.execute(status -> issues.lockNextDue().map(this::send).isPresent());
            if (!Boolean.TRUE.equals(sent)) {
                return;
            }
        }
    }

    private DueNotification send(DueNotification due) {
        try {
            CaseData caseData = objectMapper.readValue(due.caseData(), CaseData.class);
            caseData.setFinalDecisionWithGuidance(due.document());
            sendTo(due.party(), caseData, caseData.getHyphenatedCaseRef());
            issues.markSent(due.id());
            log.info("Final decision {} sent to {} for case {}", due.jobKey(), due.party(), due.caseReference());
        } catch (RuntimeException | JsonProcessingException e) {
            int attempt = due.attempts() + 1;
            Optional<Duration> retry = attempt < MAX_ATTEMPTS
                ? Optional.of(retryDelay.multipliedBy((long) attempt * attempt))
                : Optional.empty();
            issues.markAttemptFailed(due.id(), e.getClass().getSimpleName() + ": " + e.getMessage(), retry);
            if (retry.isPresent()) {
                log.warn("Final decision {} to {} for case {} failed on attempt {}; retrying in {}",
                    due.jobKey(), due.party(), due.caseReference(), attempt, retry.get(), e);
            } else {
                log.error("Final decision {} to {} for case {} failed {} times; giving up",
                    due.jobKey(), due.party(), due.caseReference(), attempt, e);
            }
        }
        return due;
    }

    private void sendTo(Party party, CaseData caseData, String caseNumber) {
        switch (party) {
            case SUBJECT -> notification.sendToSubject(caseData, caseNumber);
            case RESPONDENT -> notification.sendToRespondent(caseData, caseNumber);
            case REPRESENTATIVE -> notification.sendToRepresentative(caseData, caseNumber);
            case APPLICANT -> notification.sendToApplicant(caseData, caseNumber);
            default -> throw new IllegalStateException("A final decision is not sent to " + party);
        }
    }
}
