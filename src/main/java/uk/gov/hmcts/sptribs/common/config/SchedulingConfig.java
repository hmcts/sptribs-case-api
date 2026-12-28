package uk.gov.hmcts.sptribs.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.kagkarlsson.scheduler.Scheduler;
import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.serializer.JacksonSerializer;
import com.github.kagkarlsson.scheduler.task.Task;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
    public Scheduler scheduler(DataSource dataSource,
                               ObjectMapper objectMapper,
                               @Value("${db-scheduler.threads}") int threads,
                               @Value("${db-scheduler.polling-interval-seconds}") long pollingInterval,
                               List<Task<?>> tasks) {
        Scheduler scheduler = Scheduler.create(dataSource, tasks)
            .threads(threads)
            .pollingInterval(Duration.ofSeconds(pollingInterval))
            .serializer(new JacksonSerializer(objectMapper))
            .build();
        scheduler.start();
        return scheduler;
    }
}
