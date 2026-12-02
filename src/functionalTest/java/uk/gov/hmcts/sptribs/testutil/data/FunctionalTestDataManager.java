package uk.gov.hmcts.sptribs.testutil.data;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.KEY_CASE_CORRESPONDENCES_REFERENCE;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.KEY_CASE_DATA_ID;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.KEY_CASE_DATA_REFERENCE;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.KEY_CASE_DOCUMENTS_REFERENCE;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.KEY_CASE_EVENT_REFERENCE;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.TABLE_CASE_CORRESPONDENCES;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.TABLE_CASE_DATA;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.TABLE_CASE_DOCUMENTS;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.TABLE_CASE_EVENT;

@Component
@Profile("functional")
public class FunctionalTestDataManager {

    private static final Logger log = LoggerFactory.getLogger(FunctionalTestDataManager.class);

    private static final List<Long> testReferences = Collections.synchronizedList(new ArrayList<>());

    private static final List<Long> pendingSearchCleanupReferences = Collections.synchronizedList(new ArrayList<>());

    protected static Connection connection;

    @Autowired
    private CcdCaseCleanup ccdCaseCleanup;

    @Value("${postgres.host}")
    private String host;

    @Value("${postgres.port}")
    private String port;

    @Value("${postgres.username}")
    private String username;

    @Value("${postgres.name}")
    private String dbName;

    @Value("${postgres.password}")
    private String password;



    public void connectToDB() {
        ccdCaseCleanup.validateConfiguration();
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    log.info("Database connection already exists, reusing it.");
                    return;
                }
            } catch (SQLException e) {
                log.warn("Error checking connection state", e);
            }
        }

        String connectionString = String.format("jdbc:postgresql://%s:%s/%s", host, port, dbName);

        try {
            connection = DriverManager.getConnection(connectionString, username, password);
            log.info("Successfully connected to database: {}", connectionString);
        } catch (SQLException e) {
            log.error("Failed to establish database connection to {}.", connectionString, e);
            throw new RuntimeException("Failed to establish database connection to: " + connectionString, e);
        }
    }

    public void clearDown(long reference) throws SQLException {
        clearDownDatabase(reference);
        clearDownSearchProjections();
    }

    public void clearDownDatabase(long reference) throws SQLException {
        log.info("Starting clearDown for reference: {}", reference);

        if (ccdCaseCleanup.isEnabled()) {
            ccdCaseCleanup.deleteCcdPointer(reference);
        }

        connection.setAutoCommit(false);
        try {
            if (ccdCaseCleanup.isEnabled()) {
                CcdCaseCleanup.execute(connection, "DELETE FROM ccd.es_queue WHERE reference = ?", reference);
            }
            // Remove document links before their parents; failed cleanup rolls the whole local deletion back.
            CcdCaseCleanup.execute(connection, "DELETE FROM public.correspondence_document WHERE correspondence_id IN "
                + "(SELECT id FROM public.case_correspondences WHERE case_reference_number = ?) OR document_id IN "
                + "(SELECT id FROM public.case_documents WHERE case_reference_number = ?)", reference, reference);
            deleteCaseDocuments(reference);
            deleteCaseCorrespondences(reference);
            deleteCaseEvent(reference);
            deleteCaseData(reference);
            connection.commit();
        } catch (SQLException | RuntimeException exception) {
            connection.rollback();
            throw exception;
        } finally {
            connection.setAutoCommit(true);
        }

        testReferences.remove(reference);
        if (ccdCaseCleanup.isEnabled()) {
            addPendingSearchCleanupReference(reference);
        }
        log.info("Database clear down completed for reference: {}; CCD cleanup enabled: {}",
            reference, ccdCaseCleanup.isEnabled());
    }

    public void clearDownSearchProjections() {
        if (!ccdCaseCleanup.isEnabled()) {
            return;
        }
        List<Long> references = getPendingSearchCleanupReferences();
        if (references.isEmpty()) {
            return;
        }
        ccdCaseCleanup.deleteSearchProjections(references);
        synchronized (pendingSearchCleanupReferences) {
            pendingSearchCleanupReferences.removeAll(references);
        }
        log.info("Elasticsearch clear down completed for {} reference(s)", references.size());
    }

    public void deleteCaseDocConstants(long[] references) {
        for (long reference : references) {
            deleteCaseDocuments(reference);
        }
    }

    private void deleteCaseDocuments(long reference) {
        deleteFromTable(TABLE_CASE_DOCUMENTS, KEY_CASE_DOCUMENTS_REFERENCE, reference);
    }

    public void deleteCaseData(long reference) {
        deleteFromTable(TABLE_CASE_DATA, KEY_CASE_DATA_REFERENCE, reference);
    }

    public void deleteCaseCorrespondences(long reference) {
        deleteFromTable(TABLE_CASE_CORRESPONDENCES, KEY_CASE_CORRESPONDENCES_REFERENCE, reference);
    }

    public void deleteCaseEvent(long reference) throws SQLException {
        long caseDataId = getCaseDataId(reference);

        if (caseDataId != -1) {
            deleteFromTable(TABLE_CASE_EVENT, KEY_CASE_EVENT_REFERENCE, caseDataId);
        }
    }

    private void deleteFromTable(String table, String column, long reference) {
        String sql = "DELETE FROM " + table + " WHERE " + column + " = ?";

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, reference);
            int rowsAffected = statement.executeUpdate();
            log.info("Deleted {} row(s) for reference {} from table {}.",
                rowsAffected, reference, table);
        } catch (SQLException e) {
            log.error("Error deleting reference {} from table {}.", reference, table, e);
            throw new RuntimeException(
                "Failed to delete from " + table + " for reference: " + reference, e);
        }
    }

    private long getCaseDataId(long reference) throws SQLException {
        String sql = "SELECT " + KEY_CASE_DATA_ID + " FROM " + TABLE_CASE_DATA + " WHERE " + KEY_CASE_DATA_REFERENCE + " = ?";
        try (PreparedStatement stmt = connection.prepareStatement(sql)) {
            stmt.setLong(1, reference);
            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                return rs.getLong(KEY_CASE_DATA_ID);
            }
            return -1;
        }
    }

    public void addReference(Long id) {
        synchronized (testReferences) {
            if (!testReferences.contains(id)) {
                testReferences.add(id);
            }
        }
    }

    public List<Long> getTestReferences() {
        synchronized (testReferences) {
            return List.copyOf(testReferences);
        }
    }

    private void addPendingSearchCleanupReference(Long id) {
        synchronized (pendingSearchCleanupReferences) {
            if (!pendingSearchCleanupReferences.contains(id)) {
                pendingSearchCleanupReferences.add(id);
            }
        }
    }

    public List<Long> getPendingSearchCleanupReferences() {
        synchronized (pendingSearchCleanupReferences) {
            return List.copyOf(pendingSearchCleanupReferences);
        }
    }

    void clearPendingSearchCleanupReferences() {
        synchronized (pendingSearchCleanupReferences) {
            pendingSearchCleanupReferences.clear();
        }
    }

    public void closeAll() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                    log.info("Database connection closed.");
                }
            } catch (SQLException e) {
                log.error("Error while closing the database connection.", e);
            }
        }
    }
}
