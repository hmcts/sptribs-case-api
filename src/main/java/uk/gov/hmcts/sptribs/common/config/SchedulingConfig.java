package uk.gov.hmcts.sptribs.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.kagkarlsson.scheduler.Scheduler;
import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.event.ExecutionInterceptor;
import com.github.kagkarlsson.scheduler.event.SchedulerListener;
import com.github.kagkarlsson.scheduler.serializer.JacksonSerializer;
import com.github.kagkarlsson.scheduler.task.Task;
import com.github.kagkarlsson.scheduler.task.helper.RecurringTask;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.DependsOn;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.TransactionAwareDataSourceProxy;

import java.time.Duration;
import java.util.List;
import javax.sql.DataSource;

/**
 * db-scheduler: tasks stored in the {@code scheduled_tasks} table and run by whichever instance has
 * the executor enabled. A task is registered by declaring a bean of type {@code Task<?>}.
 */
@Configuration
@Slf4j
public class SchedulingConfig {

    /**
     * Schedules tasks but does not run them, so it is present on every instance.
     *
     * <p>It writes through the caller's transaction: a task scheduled in a transaction that rolls
     * back is never run.
     */
    @Bean
    @Primary
    public SchedulerClient schedulerClient(DataSource dataSource, ObjectMapper objectMapper) {
        return SchedulerClient.Builder
            .create(new TransactionAwareDataSourceProxy(dataSource))
            .serializer(new JacksonSerializer(objectMapper))
            .build();
    }

    /**
     * Runs tasks, only where {@code db-scheduler.executor-enabled} is true. Instances share the
     * table to coordinate.
     */
    @Bean(destroyMethod = "stop")
    @ConditionalOnProperty(prefix = "db-scheduler", name = "executor-enabled", havingValue = "true")
    @DependsOn("schedulerClient")
    public Scheduler scheduler(DataSource dataSource,
                               ObjectMapper objectMapper,
                               @Value("${db-scheduler.threads}") int threadCount,
                               @Value("${db-scheduler.polling-interval-seconds}") long interval,
                               List<Task<?>> tasks,
                               List<SchedulerListener> schedulerListeners,
                               List<ExecutionInterceptor> executionInterceptors) {
        log.info("Starting scheduler");

        // One-time tasks are scheduled on demand; recurring tasks are also handed to startTasks()
        // so they are scheduled on startup.
        List<Task<?>> oneTimeTasks = tasks.stream()
            .filter(task -> !(task instanceof RecurringTask))
            .toList();

        var builder = Scheduler.create(dataSource, oneTimeTasks)
            .threads(threadCount)
            .pollingInterval(Duration.ofSeconds(interval))
            .serializer(new JacksonSerializer(objectMapper))
            .registerShutdownHook();

        for (Task<?> task : tasks) {
            if (task instanceof RecurringTask<?> recurringTask) {
                builder.startTasks(recurringTask);
            }
        }

        schedulerListeners.forEach(builder::addSchedulerListener);
        executionInterceptors.forEach(builder::addExecutionInterceptor);

        Scheduler scheduler = builder.build();
        scheduler.start();
        return scheduler;
    }
}
