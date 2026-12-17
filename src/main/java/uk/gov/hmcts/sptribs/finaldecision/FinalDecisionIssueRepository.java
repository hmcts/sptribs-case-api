package uk.gov.hmcts.sptribs.finaldecision;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/**
 * The final decisions issued on cases, and the notifications each one sends once its notice and
 * guidance have been joined.
 */
@Repository
@RequiredArgsConstructor
public class FinalDecisionIssueRepository {

    private final NamedParameterJdbcTemplate db;

    /** A notification due to be sent, with what it is written from. */
    public record DueNotification(long id, String jobKey, Party party, int attempts, long caseReference,
                                  String caseData, Document document) {
    }

    public void insert(String jobKey, long caseReference, String caseData, List<Party> recipients) {
        db.update("""
            insert into final_decision_issue (job_key, case_reference_number, case_data, status)
            values (:key, :case, cast(:data as jsonb), 'RENDERING')
            """, new MapSqlParameterSource("key", jobKey).addValue("case", caseReference).addValue("data", caseData));
        for (Party party : recipients) {
            db.update("""
                insert into final_decision_notification (job_key, party, status)
                values (:key, :party, 'WAITING')
                """, new MapSqlParameterSource("key", jobKey).addValue("party", party.name()));
        }
    }

    /** Records the joined document and releases the issue's notifications. */
    public void markReady(String jobKey, Document document) {
        db.update("""
            update final_decision_issue
            set status = 'READY', document_url = :url, document_binary_url = :binaryUrl,
                document_filename = :filename, completed_at = now()
            where job_key = :key
            """, new MapSqlParameterSource("key", jobKey)
            .addValue("url", document.getUrl())
            .addValue("binaryUrl", document.getBinaryUrl())
            .addValue("filename", document.getFilename()));
        db.update("""
            update final_decision_notification set status = 'PENDING', next_attempt_at = now()
            where job_key = :key and status = 'WAITING'
            """, new MapSqlParameterSource("key", jobKey));
    }

    /** The document could not be made, so none of the issue's notifications can be sent. */
    public void markFailed(String jobKey, String reason) {
        db.update("""
            update final_decision_issue set status = 'FAILED', failure = :reason, completed_at = now()
            where job_key = :key
            """, new MapSqlParameterSource("key", jobKey).addValue("reason", reason));
        db.update("""
            update final_decision_notification set status = 'FAILED', last_error = :reason
            where job_key = :key and status = 'WAITING'
            """, new MapSqlParameterSource("key", jobKey).addValue("reason", reason));
    }

    /** The case's most recently joined final decision, shown on the case. */
    public Optional<Document> latestDocument(long caseReference) {
        return db.query("""
                select document_url, document_binary_url, document_filename from final_decision_issue
                where case_reference_number = :case and status = 'READY'
                order by completed_at desc limit 1
                """, new MapSqlParameterSource("case", caseReference),
            (rs, i) -> Document.builder()
                .url(rs.getString("document_url"))
                .binaryUrl(rs.getString("document_binary_url"))
                .filename(rs.getString("document_filename"))
                .categoryId(FinalDecisionIssues.CATEGORY)
                .build())
            .stream().findFirst();
    }

    /**
     * Locks the next notification due, skipping any another instance holds. Call in a transaction;
     * the lock is held until it ends.
     */
    public Optional<DueNotification> lockNextDue() {
        return db.query("""
                select n.id, n.job_key, n.party, n.attempts, i.case_reference_number, i.case_data::text as case_data,
                       i.document_url, i.document_binary_url, i.document_filename
                from final_decision_notification n
                join final_decision_issue i on i.job_key = n.job_key
                where n.status = 'PENDING' and n.next_attempt_at <= now()
                order by n.next_attempt_at
                limit 1
                for update of n skip locked
                """, new MapSqlParameterSource(),
            (rs, i) -> new DueNotification(
                rs.getLong("id"),
                rs.getString("job_key"),
                Party.valueOf(rs.getString("party")),
                rs.getInt("attempts"),
                rs.getLong("case_reference_number"),
                rs.getString("case_data"),
                Document.builder()
                    .url(rs.getString("document_url"))
                    .binaryUrl(rs.getString("document_binary_url"))
                    .filename(rs.getString("document_filename"))
                    .categoryId(FinalDecisionIssues.CATEGORY)
                    .build()))
            .stream().findFirst();
    }

    public void markSent(long id) {
        db.update("""
            update final_decision_notification
            set status = 'SENT', attempts = attempts + 1, sent_at = now(), last_error = null
            where id = :id
            """, new MapSqlParameterSource("id", id));
    }

    public void markAttemptFailed(long id, String error, Optional<Duration> retryAfter) {
        db.update("""
            update final_decision_notification
            set attempts = attempts + 1, last_error = :error,
                status = case when :retry then 'PENDING' else 'FAILED' end,
                next_attempt_at = case when :retry then now() + (:retryMillis * interval '1 millisecond') end
            where id = :id
            """, new MapSqlParameterSource("id", id)
            .addValue("error", error)
            .addValue("retry", retryAfter.isPresent())
            .addValue("retryMillis", retryAfter.map(Duration::toMillis).orElse(0L)));
    }
}
