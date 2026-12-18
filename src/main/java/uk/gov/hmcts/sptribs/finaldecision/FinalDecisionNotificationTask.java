package uk.gov.hmcts.sptribs.finaldecision;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.CompletionHandler;
import com.github.kagkarlsson.scheduler.task.FailureHandler;
import com.github.kagkarlsson.scheduler.task.TaskDescriptor;
import com.github.kagkarlsson.scheduler.task.helper.CustomTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.CaseRepository;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.notification.dispatcher.CaseFinalDecisionIssuedNotification;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.time.Duration;
import java.time.Instant;

/**
 * Sends a final decision, joined with its guidance, to one party. Scheduled by
 * {@link FinalDecisionNotice} once the joined document is on the case, one task a party, and
 * retried on failure.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FinalDecisionNotificationTask {

    public static final TaskDescriptor<Data> DESCRIPTOR =
        TaskDescriptor.of("final-decision-notification", Data.class);

    /**
     * What a task needs: the case, with its joined document, is read when it runs.
     */
    public record Data(long caseReference, Party party) {
    }

    private final SchedulerClient schedulerClient;
    private final CaseRepository<CaseData, State> cases;
    private final CaseFinalDecisionIssuedNotification notification;

    @Value("${final-decision.notification.max-retries}")
    private final int maxRetries;

    @Value("${final-decision.notification.backoff-delay}")
    private final Duration backoffDelay;

    /**
     * Schedules the notification of {@code party}, once for the job, in the caller's transaction.
     */
    public void schedule(String jobKey, long caseReference, Party party) {
        schedulerClient.scheduleIfNotExists(DESCRIPTOR
            .instance(jobKey + ":" + party)
            .data(new Data(caseReference, party))
            .scheduledTo(Instant.now()));
    }

    @Bean
    public CustomTask<Data> finalDecisionNotification() {
        return Tasks.custom(DESCRIPTOR)
            .onFailure(new FailureHandler.MaxRetriesFailureHandler<>(
                maxRetries,
                new FailureHandler.ExponentialBackoffFailureHandler<>(backoffDelay),
                (complete, operations) -> {
                    log.error("Final decision notification {} failed for the last time and was not sent",
                        complete.getExecution().taskInstance.getId(), complete.getCause().orElse(null));
                    operations.stop();
                }
            ))
            .execute((taskInstance, executionContext) -> {
                send(taskInstance.getData());
                return new CompletionHandler.OnCompleteRemove<>();
            });
    }

    void send(Data data) {
        CaseData caseData = cases.find(data.caseReference())
            .orElseThrow(() -> new IllegalStateException("Case " + data.caseReference() + " not found"))
            .data();
        if (caseData.getFinalDecisionWithGuidance() == null) {
            throw new IllegalStateException("Case " + data.caseReference() + " has no joined final decision");
        }

        String caseNumber = caseData.getHyphenatedCaseRef();
        switch (data.party()) {
            case SUBJECT -> notification.sendToSubject(caseData, caseNumber);
            case RESPONDENT -> notification.sendToRespondent(caseData, caseNumber);
            case REPRESENTATIVE -> notification.sendToRepresentative(caseData, caseNumber);
            case APPLICANT -> notification.sendToApplicant(caseData, caseNumber);
            default -> throw new IllegalArgumentException("A final decision is not sent to " + data.party());
        }
        log.info("Final decision sent to {} for case {}", data.party(), data.caseReference());
    }
}
