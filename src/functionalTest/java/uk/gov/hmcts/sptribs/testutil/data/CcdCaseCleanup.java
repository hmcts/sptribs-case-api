package uk.gov.hmcts.sptribs.testutil.data;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/** Removes the central CCD pointer and search projections for explicitly registered test cases only. */
@Component
@Profile("functional")
public class CcdCaseCleanup {
    private static final String CASE_TYPE = "CriminalInjuriesCompensation";
    private static final ObjectMapper MAPPER = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${test-case-cleanup.enabled:false}")
    private boolean enabled;
    @Value("${test-case-cleanup.ccd-jdbc-url:}")
    private String jdbcUrl;
    @Value("${test-case-cleanup.ccd-username:}")
    private String username;
    @Value("${test-case-cleanup.ccd-password:}")
    private String password;
    @Value("${test-case-cleanup.elasticsearch-url:}")
    private String elasticsearchUrl;
    @Value("${test-case-cleanup.elasticsearch-username:}")
    private String elasticsearchUsername;
    @Value("${test-case-cleanup.elasticsearch-password:}")
    private String elasticsearchPassword;

    public boolean isEnabled() {
        return enabled;
    }

    public void validateConfiguration() {
        if (enabled && (jdbcUrl == null || jdbcUrl.isBlank()
            || username == null || username.isBlank()
            || parseElasticsearchUrls().isEmpty())) {
            throw new IllegalStateException("Test cleanup requires CCD JDBC URL, username and Elasticsearch URL");
        }
    }

    public void deleteCcdPointer(long reference) throws SQLException {
        try (Connection ccd = DriverManager.getConnection(jdbcUrl, username, password)) {
            ccd.setAutoCommit(false);
            try {
                deletePointer(ccd, reference);
                ccd.commit();
            } catch (SQLException | RuntimeException exception) {
                ccd.rollback();
                throw exception;
            }
        }
    }

    // CCD IDs are independent of the IDs in the decentralised service database.
    void deletePointer(Connection ccd, long reference) throws SQLException {
        try (PreparedStatement select = ccd.prepareStatement(
            "SELECT id, case_type_id FROM public.case_data WHERE reference = ? FOR UPDATE")) {
            select.setLong(1, reference);
            try (ResultSet result = select.executeQuery()) {
                if (!result.next()) {
                    return; // Idempotent retry after a successful database deletion.
                }
                if (!CASE_TYPE.equals(result.getString("case_type_id"))) {
                    throw new IllegalStateException("Refusing cleanup of another case type for " + reference);
                }
                long id = result.getLong("id");
                execute(ccd, "DELETE FROM public.case_link WHERE case_id = ? OR linked_case_id = ?", id, id);
                execute(ccd, "DELETE FROM public.case_users_audit WHERE case_data_id = ?", id);
                execute(ccd, "DELETE FROM public.case_users WHERE case_data_id = ?", id);
                execute(ccd, "DELETE FROM public.date_case_closed WHERE ccd_case_number = ?", reference);
                execute(ccd, "DELETE FROM public.case_event_significant_items WHERE case_event_id IN "
                    + "(SELECT id FROM public.case_event WHERE case_data_id = ?)", id);
                execute(ccd, "DELETE FROM public.case_event WHERE case_data_id = ?", id);
                execute(ccd, "DELETE FROM public.case_data WHERE id = ?", id);
            }
        }
    }

    static void execute(Connection database, String sql, long... values) throws SQLException {
        try (PreparedStatement statement = database.prepareStatement(sql)) {
            for (int index = 0; index < values.length; index++) {
                statement.setLong(index + 1, values[index]);
            }
            statement.executeUpdate();
        }
    }

    public void deleteSearchProjections(long reference) {
        deleteSearchProjections(List.of(reference));
    }

    public void deleteSearchProjections(Collection<Long> references) {
        List<Long> distinctReferences = references.stream().distinct().toList();
        if (distinctReferences.isEmpty()) {
            return;
        }
        // Delete repeatedly: Logstash may have read the case before the database transaction committed.
        // A quiet window is bounded convergence, not a distributed transaction with Logstash.
        long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
        long quietSince = System.nanoTime();
        do {
            long deleted = deleteSearchProjection(distinctReferences);
            if (deleted > 0 || countSearchProjections(distinctReferences) > 0) {
                quietSince = System.nanoTime();
            } else if (System.nanoTime() - quietSince >= Duration.ofSeconds(10).toNanos()) {
                return;
            }
            try {
                Thread.sleep(1000);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted during case cleanup", exception);
            }
        } while (System.nanoTime() < deadline);
        throw new IllegalStateException("Case keeps reappearing in Elasticsearch: " + distinctReferences);
    }

    long deleteSearchProjection(long reference) {
        return deleteSearchProjection(List.of(reference));
    }

    long deleteSearchProjection(Collection<Long> references) {
        JsonNode response = request("_delete_by_query?refresh=true", references);
        if (!response.path("deleted").isIntegralNumber() || response.path("deleted").asLong() < 0
            || !response.has("failures") || !response.get("failures").isArray()
            || !response.get("failures").isEmpty() || response.path("timed_out").asBoolean(true)
            || response.path("version_conflicts").asLong(-1) != 0) {
            throw new IllegalStateException("Elasticsearch deletion failed for " + references + ": " + response);
        }
        return response.get("deleted").longValue();
    }

    long countSearchProjections(long reference) {
        return countSearchProjections(List.of(reference));
    }

    long countSearchProjections(Collection<Long> references) {
        JsonNode response = request("_count", references);
        if (!response.path("count").isIntegralNumber() || response.path("count").asLong() < 0
            || response.path("_shards").path("failed").asInt(-1) != 0) {
            throw new IllegalStateException("Elasticsearch verification failed for " + references + ": " + response);
        }
        return response.get("count").longValue();
    }

    List<String> parseElasticsearchUrls() {
        if (elasticsearchUrl == null || elasticsearchUrl.isBlank()) {
            return List.of();
        }
        return Arrays.stream(elasticsearchUrl.split(","))
            .map(CcdCaseCleanup::normalizeElasticsearchUrl)
            .filter(url -> !url.isBlank())
            .toList();
    }

    static String normalizeElasticsearchUrl(String rawUrl) {
        String trimmed = rawUrl.trim().replaceAll("^[\"']+|[\"']+$", "").trim();
        if (trimmed.isBlank()) {
            return "";
        }
        boolean hasScheme = trimmed.startsWith("http://") || trimmed.startsWith("https://");
        String withScheme = hasScheme ? trimmed : "http://" + trimmed;
        String normalized = withScheme.replaceAll("/+$", "");
        URI uri = URI.create(normalized);
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("Invalid Elasticsearch URL: " + rawUrl);
        }
        if (!hasScheme && uri.getPort() == -1) {
            normalized = normalized + ":9200";
        }
        return normalized;
    }

    private String buildAuthorizationHeader() {
        if (elasticsearchUsername == null || elasticsearchUsername.isBlank()) {
            return null;
        }
        String credentials = elasticsearchUsername + ":"
            + (elasticsearchPassword == null ? "" : elasticsearchPassword);
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    private String buildReferenceQuery(Collection<Long> references) {
        if (references.size() == 1) {
            return "{\"query\":{\"term\":{\"reference.keyword\":\"" + references.iterator().next() + "\"}}}";
        }
        String terms = references.stream()
            .map(reference -> "\"" + reference + "\"")
            .collect(Collectors.joining(","));
        return "{\"query\":{\"terms\":{\"reference.keyword\":[" + terms + "]}}}";
    }

    private JsonNode request(String operation, Collection<Long> references) {
        List<String> baseUrls = parseElasticsearchUrls();
        if (baseUrls.isEmpty()) {
            throw new IllegalStateException("Elasticsearch URL is not configured");
        }
        String query = buildReferenceQuery(references);
        IOException lastFailure = null;
        for (String baseUrl : baseUrls) {
            // Explicit indices avoid touching unrelated services. Missing indices are allowed for fresh previews.
            URI uri = URI.create(baseUrl
                + "/criminalinjuriescompensation_cases,global_search/" + operation
                + (operation.contains("?") ? "&" : "?") + "ignore_unavailable=true&allow_no_indices=true");
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(query));
            String authHeader = buildAuthorizationHeader();
            if (authHeader != null) {
                requestBuilder.header("Authorization", authHeader);
            }
            try {
                HttpResponse<String> response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) {
                    throw new IllegalStateException("Elasticsearch HTTP " + response.statusCode() + " for " + references
                        + ": " + response.body());
                }
                return MAPPER.readTree(response.body());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Interrupted during Elasticsearch cleanup", exception);
            } catch (IOException exception) {
                lastFailure = exception;
            }
        }
        throw new IllegalStateException("Cannot clean Elasticsearch case " + references, lastFailure);
    }
}
