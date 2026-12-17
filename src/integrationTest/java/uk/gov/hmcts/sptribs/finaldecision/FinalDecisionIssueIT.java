package uk.gov.hmcts.sptribs.finaldecision;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringExtension;
import org.springframework.transaction.support.TransactionTemplate;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJob;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJobFailure;
import uk.gov.hmcts.ccd.sdk.doctoolkit.UploadedDoc;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.IntegrationTestBase;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.ContactPreferenceType;
import uk.gov.hmcts.sptribs.ciccase.model.NotificationResponse;
import uk.gov.hmcts.sptribs.ciccase.model.PartiesCIC;
import uk.gov.hmcts.sptribs.common.config.WebMvcConfig;
import uk.gov.hmcts.sptribs.document.model.CaseworkerCICDocument;
import uk.gov.hmcts.sptribs.manager.CaseDataITManager;
import uk.gov.hmcts.sptribs.notification.NotificationServiceCIC;
import uk.gov.hmcts.sptribs.notification.exception.NotificationException;
import uk.gov.hmcts.sptribs.notification.model.NotificationRequest;
import uk.gov.hmcts.sptribs.notification.model.Party;
import uk.gov.hmcts.sptribs.testutil.IdamWireMock;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.common.CommonConstants.FINAL_DECISION_GUIDANCE;
import static uk.gov.hmcts.sptribs.common.CommonConstants.FINAL_DECISION_NOTICE;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID_HYPHENATED;

/**
 * Issuing a final decision against the real database: the render is queued with the event, the
 * joined document releases the notifications, and each party is sent it once. Notify and CDAM sit
 * behind {@link NotificationServiceCIC}, the only stand-in; the doc toolkit's worker is off so the
 * test hands over the rendered document itself.
 */
@ExtendWith(SpringExtension.class)
@ContextConfiguration(initializers = {IdamWireMock.PropertiesInitializer.class})
@TestPropertySource(properties = {
    "final-decision.notifications.enabled=true",
    "final-decision.notifications.poll-delay=PT1H",
    "final-decision.notifications.retry-delay=PT1M"
})
class FinalDecisionIssueIT extends IntegrationTestBase {

    private static final Document NOTICE = document(UUID.randomUUID(), "Final-decision-notice.pdf");
    private static final Document ANNEX = document(UUID.randomUUID(), "Final-decision-annex.pdf");
    private static final Document JOINED = document(UUID.randomUUID(), "Final-decision-notice-with-guidance.pdf");

    @Autowired
    private FinalDecisionIssues finalDecisionIssues;

    @Autowired
    private RenderedDocumentsHandler handler;

    @Autowired
    private FinalDecisionNotificationSender sender;

    @Autowired
    private CaseDataITManager caseDataITManager;

    @Autowired
    private NamedParameterJdbcTemplate db;

    @Autowired
    private TransactionTemplate transaction;

    @MockitoBean
    private NotificationServiceCIC notificationService;

    @MockitoBean
    private WebMvcConfig webMvcConfig;

    @BeforeAll
    static void startIdam() {
        IdamWireMock.start();
    }

    @AfterAll
    static void stopIdam() {
        IdamWireMock.stopAndReset();
    }

    @BeforeEach
    void caseAwaitingOutcome() {
        caseDataITManager.addCaseData(TEST_CASE_ID, "AwaitingOutcome", "{}");
        when(notificationService.sendEmail(any(), anyList(), anyString(), any())).thenReturn(NotificationResponse.builder().build());
    }

    @AfterEach
    void clearIssues() {
        db.update("delete from bundling.doc_job", Map.of());
        db.update("delete from final_decision_issue", Map.of());
        db.update("delete from case_documents", Map.of());
        reset(notificationService);
    }

    @Test
    void sendsTheJoinedDocumentToEachPartyOnceItIsReady() {
        String key = issue();

        assertThat(db.queryForList("select job_key from bundling.doc_job", Map.of(), String.class)).containsExactly(key);
        sender.sendDue();
        verify(notificationService, never()).sendEmail(any(), anyList(), anyString(), any());

        complete(key);

        assertThat(finalDecisionIssues.latestDocument(TEST_CASE_ID)).hasValueSatisfying(document ->
            assertThat(document.getUrl()).isEqualTo(JOINED.getUrl()));
        assertThat(db.queryForObject("select count(*) from case_documents where document_url = :url",
            Map.of("url", JOINED.getUrl()), Integer.class)).isEqualTo(1);

        sender.sendDue();

        ArgumentCaptor<NotificationRequest> requests = ArgumentCaptor.forClass(NotificationRequest.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<CaseworkerCICDocument>> attachments = ArgumentCaptor.forClass(List.class);
        verify(notificationService).sendEmail(requests.capture(), attachments.capture(), eq(TEST_CASE_ID_HYPHENATED), eq(Party.SUBJECT));
        verify(notificationService).sendEmail(any(), anyList(), eq(TEST_CASE_ID_HYPHENATED), eq(Party.RESPONDENT));
        verify(notificationService).sendEmail(any(), anyList(), eq(TEST_CASE_ID_HYPHENATED), eq(Party.APPLICANT));

        String joinedId = JOINED.getUrl().substring(JOINED.getUrl().lastIndexOf('/') + 1);
        assertThat(requests.getValue().getTemplateDocumentVars())
            .containsEntry(FINAL_DECISION_NOTICE, joinedId)
            .containsEntry(FINAL_DECISION_GUIDANCE, "");
        assertThat(attachments.getValue()).extracting(CaseworkerCICDocument::getDocumentLink)
            .extracting(Document::getUrl).containsExactly(JOINED.getUrl());
        assertThat(statuses(key)).containsOnly("SENT");

        sender.sendDue();
        verify(notificationService, times(3)).sendEmail(any(), anyList(), anyString(), any());
    }

    @Test
    void retriesAPartyWhoseNotificationFailedWithoutResendingToTheOthers() {
        String key = issue();
        complete(key);
        when(notificationService.sendEmail(any(), anyList(), anyString(), eq(Party.RESPONDENT)))
            .thenThrow(new NotificationException(new RuntimeException("Notify is down")))
            .thenReturn(NotificationResponse.builder().build());

        sender.sendDue();

        assertThat(db.queryForObject("""
            select status || ' ' || attempts from final_decision_notification
            where job_key = :key and party = 'RESPONDENT'
            """, Map.of("key", key), String.class)).isEqualTo("PENDING 1");
        sender.sendDue();
        verify(notificationService, times(1)).sendEmail(any(), anyList(), anyString(), eq(Party.RESPONDENT));

        // The retry delay passes.
        db.update("update final_decision_notification set next_attempt_at = now() where status = 'PENDING'", Map.of());
        sender.sendDue();

        verify(notificationService, times(2)).sendEmail(any(), anyList(), anyString(), eq(Party.RESPONDENT));
        verify(notificationService, times(1)).sendEmail(any(), anyList(), anyString(), eq(Party.SUBJECT));
        assertThat(statuses(key)).containsOnly("SENT");
    }

    @Test
    void sendsNothingWhenTheDocumentCannotBeMade() {
        String key = issue();

        transaction.executeWithoutResult(status -> handler.failed(job(key),
            new DocJobFailure("UNAVAILABLE", "CDAM could not be reached", List.of())));
        sender.sendDue();

        verify(notificationService, never()).sendEmail(any(), anyList(), anyString(), any());
        assertThat(statuses(key)).containsOnly("FAILED");
        assertThat(db.queryForObject("select status from final_decision_issue where job_key = :key",
            Map.of("key", key), String.class)).isEqualTo("FAILED");
        assertThat(finalDecisionIssues.latestDocument(TEST_CASE_ID)).isEmpty();
    }

    /** Issues a decision as the event does, in one transaction, and returns its key. */
    private String issue() {
        transaction.executeWithoutResult(status -> finalDecisionIssues.issue(TEST_CASE_ID, caseData(), NOTICE, ANNEX));
        return db.queryForObject("select job_key from final_decision_issue", Map.of(), String.class);
    }

    private void complete(String key) {
        transaction.executeWithoutResult(status -> handler.completed(job(key), new UploadedDoc(JOINED, 3, List.of())));
    }

    private static DocJob job(String key) {
        return new DocJob(TEST_CASE_ID, key, 1);
    }

    private List<String> statuses(String key) {
        return db.queryForList("select status from final_decision_notification where job_key = :key",
            Map.of("key", key), String.class);
    }

    private static CaseData caseData() {
        CicCase cicCase = CicCase.builder()
            .caseSubcategory(CaseSubcategory.OTHER)
            .partiesCIC(Set.of(PartiesCIC.SUBJECT, PartiesCIC.APPLICANT))
            .contactPreferenceType(ContactPreferenceType.EMAIL)
            .fullName("Subject Name")
            .email("subject@example.com")
            .applicantFullName("Applicant Name")
            .applicantEmailAddress("applicant@example.com")
            .respondentName("Appeals Team")
            .respondentEmail("respondent@example.com")
            .build();
        return CaseData.builder()
            .cicCase(cicCase)
            .hyphenatedCaseRef(TEST_CASE_ID_HYPHENATED)
            .build();
    }

    private static Document document(UUID id, String filename) {
        String url = "http://dm-store/documents/" + id;
        return Document.builder().url(url).binaryUrl(url + "/binary").filename(filename).build();
    }
}
