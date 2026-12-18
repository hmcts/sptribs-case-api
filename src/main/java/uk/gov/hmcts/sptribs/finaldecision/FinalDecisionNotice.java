package uk.gov.hmcts.sptribs.finaldecision;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.CaseRepository;
import uk.gov.hmcts.ccd.sdk.doctoolkit.Classification;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJob;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJobFailure;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJobHandler;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocJobs;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocSource;
import uk.gov.hmcts.ccd.sdk.doctoolkit.PdfPart;
import uk.gov.hmcts.ccd.sdk.doctoolkit.PdfRequest;
import uk.gov.hmcts.ccd.sdk.doctoolkit.UploadedDoc;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.CaseSubcategory;
import uk.gov.hmcts.sptribs.ciccase.model.CicCase;
import uk.gov.hmcts.sptribs.ciccase.model.PartiesCIC;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;
import uk.gov.hmcts.sptribs.notification.model.Party;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The final decision notice the parties are sent: the notice followed by its guidance. The issuing
 * event {@link #submit submits} the join to the doc toolkit, whose worker hands the joined document
 * back to {@link #completed} in the background.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FinalDecisionNotice implements DocJobHandler {

    public static final String KEY_PREFIX = "final-decision-";

    private static final String CATEGORY = DocumentType.TRIBUNAL_DIRECTION.getCategory();

    private static final String GUIDANCE = "final-decision/Final-decision-guidance.pdf";

    private final DocJobs docJobs;
    private final DocumentsService documentsService;
    private final CaseRepository<CaseData, State> cases;
    private final FinalDecisionNotificationTask notifications;

    private final byte[] guidance = readGuidance();

    /**
     * Queues the joining of {@code notice} with the guidance. Called in the issuing event, so nothing
     * is queued if the event does not save.
     */
    public void submit(long caseReference, Document notice) {
        String key = KEY_PREFIX + UUID.randomUUID();
        PdfRequest request = PdfRequest.builder("Final decision notice")
            .fileName(fileName(notice))
            .document(notice)
            .document(PdfPart.builder(DocSource.bytes(guidance, "Final-decision-guidance.pdf", "application/pdf"))
                .title("Final decision guidance")
                .build())
            .category(CATEGORY)
            .classification(Classification.RESTRICTED)
            .build();
        docJobs.submit(caseReference, key, request);
        log.info("Final decision {} queued for case {}", key, caseReference);
    }

    /**
     * Saves the joined document and schedules its notifications. Runs in the worker's transaction,
     * holding the case lock: what it saves and schedules commits with the document.
     */
    @Override
    public void completed(DocJob job, UploadedDoc uploaded) {
        requireFinalDecision(job);
        documentsService.buildAndSaveNewDocumentEntity(uploaded.document(), job.caseReference(),
            DocumentType.TRIBUNAL_DIRECTION, CaseDocumentType.FINAL_DECISION_WITH_GUIDANCE);

        CaseData caseData = cases.find(job.caseReference())
            .orElseThrow(() -> new IllegalStateException("Case " + job.caseReference() + " not found"))
            .data();
        List<Party> recipients = recipients(caseData);
        recipients.forEach(party -> notifications.schedule(job.key(), job.caseReference(), party));
        log.info("Final decision {} for case {} saved; notifications scheduled for {}",
            job.key(), job.caseReference(), recipients);
    }

    @Override
    public void failed(DocJob job, DocJobFailure failure) {
        requireFinalDecision(job);
        log.error("Final decision {} for case {} could not be made and was not sent: {} {}",
            job.key(), job.caseReference(), failure.reason(), failure.message());
    }

    /**
     * The parties a final decision is sent to.
     */
    public static List<Party> recipients(CaseData caseData) {
        CicCase cicCase = caseData.getCicCase();
        List<Party> parties = new ArrayList<>();
        if (cicCase.getCaseSubcategory() != CaseSubcategory.FATAL
            && cicCase.getCaseSubcategory() != CaseSubcategory.MINOR) {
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

    // The service's only doc job; another needs the handler to tell them apart.
    private static void requireFinalDecision(DocJob job) {
        if (!job.key().startsWith(KEY_PREFIX)) {
            throw new IllegalArgumentException("No handler for document " + job.key());
        }
    }

    private static String fileName(Document notice) {
        String name = Optional.ofNullable(notice.getFilename()).orElse("Final-decision-notice")
            .replaceAll("(?i)\\.pdf$", "");
        return name + "-with-guidance.pdf";
    }

    private static byte[] readGuidance() {
        try (InputStream in = new ClassPathResource(GUIDANCE).getInputStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + GUIDANCE, e);
        }
    }
}
