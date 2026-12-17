package uk.gov.hmcts.sptribs.finaldecision;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.ccd.sdk.doctoolkit.Classification;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJob;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJobFailure;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJobs;
import uk.gov.hmcts.ccd.sdk.doctoolkit.PdfRequest;
import uk.gov.hmcts.ccd.sdk.doctoolkit.UploadedDoc;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.PartiesCIC;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Issuing a final decision: the notice and its guidance annex are joined into one document in the
 * background, which is then stored on the case and sent to the parties.
 *
 * <p>{@link #issue} runs in the issuing event's transaction, so the render and the notifications are
 * queued only if the event saves. The doc toolkit fetches the notice once the event has saved it to
 * the case, which CDAM needs before it lets the notice be read.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FinalDecisionIssues {

    /** Each issue is its own document, so a later issue never replaces an earlier one's render. */
    public static final String KEY_PREFIX = "final-decision-";

    public static final String CATEGORY = DocumentType.TRIBUNAL_DIRECTION.getCategory();

    private final DocJobs docJobs;
    private final FinalDecisionIssueRepository issues;
    private final DocumentsService documentsService;
    private final ObjectMapper objectMapper;

    /**
     * Queues the joining of {@code notice} and {@code annex}, and the notifications that follow.
     */
    public void issue(long caseReference, CaseData caseData, Document notice, Document annex) {
        String key = KEY_PREFIX + UUID.randomUUID();
        PdfRequest request = PdfRequest.builder("Final decision notice")
            .fileName(fileName(notice))
            .document(notice)
            .document(annex)
            .category(CATEGORY)
            .classification(Classification.RESTRICTED)
            .build();
        issues.insert(key, caseReference, snapshot(caseData), recipients(caseData));
        docJobs.submit(caseReference, key, request);
        log.info("Final decision {} issued for case {}", key, caseReference);
    }

    /** The parties a final decision is sent to. */
    public static List<Party> recipients(CaseData caseData) {
        CicCase cicCase = caseData.getCicCase();
        List<Party> parties = new ArrayList<>();
        if (cicCase.getCaseSubcategory() != CaseSubcategory.FATAL && cicCase.getCaseSubcategory() != CaseSubcategory.MINOR) {
            parties.add(Party.SUBJECT);
        }
        parties.add(Party.RESPONDENT);
        if (cicCase.getPartiesCIC() != null && cicCase.getPartiesCIC().contains(PartiesCIC.REPRESENTATIVE)) {
            parties.add(Party.REPRESENTATIVE);
        }
        if (cicCase.getPartiesCIC() != null && cicCase.getPartiesCIC().contains(PartiesCIC.APPLICANT)) {
            parties.add(Party.APPLICANT);
        }
        return parties;
    }

    public boolean handles(DocJob job) {
        return job.key().startsWith(KEY_PREFIX);
    }

    /** The joined document: stored on the case, and its notifications released. */
    public void completed(DocJob job, UploadedDoc uploaded) {
        Document document = uploaded.document();
        document.setCategoryId(CATEGORY);
        issues.markReady(job.key(), document);
        documentsService.buildAndSaveNewDocumentEntity(document, job.caseReference(),
            DocumentType.TRIBUNAL_DIRECTION, CaseDocumentType.FINAL_DECISION);
        log.info("Final decision {} for case {} is ready; notifications queued", job.key(), job.caseReference());
    }

    public void failed(DocJob job, DocJobFailure failure) {
        issues.markFailed(job.key(), failure.reason() + ": " + failure.message());
        log.error("Final decision {} for case {} could not be made, so it was not sent: {} {}",
            job.key(), job.caseReference(), failure.reason(), failure.message());
    }

    /** The case's joined final decision, for the case view. */
    public Optional<Document> latestDocument(long caseReference) {
        return issues.latestDocument(caseReference);
    }

    private String snapshot(CaseData caseData) {
        try {
            return objectMapper.writeValueAsString(caseData);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not record the case for its final decision notifications", e);
        }
    }

    private static String fileName(Document notice) {
        String name = Optional.ofNullable(notice.getFilename()).orElse("Final-decision-notice")
            .replaceAll("(?i)\\.pdf$", "");
        return name + "-with-guidance.pdf";
    }
}
