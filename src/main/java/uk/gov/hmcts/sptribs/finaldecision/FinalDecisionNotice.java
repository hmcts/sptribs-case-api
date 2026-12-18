package uk.gov.hmcts.sptribs.finaldecision;

import com.github.kagkarlsson.scheduler.SchedulerClient;
import com.github.kagkarlsson.scheduler.task.CompletionHandler;
import com.github.kagkarlsson.scheduler.task.TaskDescriptor;
import com.github.kagkarlsson.scheduler.task.helper.CustomTask;
import com.github.kagkarlsson.scheduler.task.helper.Tasks;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.CaseRepository;
import uk.gov.hmcts.ccd.sdk.SystemEventExecutor;
import uk.gov.hmcts.ccd.sdk.SystemEventResult;
import uk.gov.hmcts.ccd.sdk.doctoolkit.Classification;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocSource;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocToolkit;
import uk.gov.hmcts.ccd.sdk.doctoolkit.DocToolkitException;
import uk.gov.hmcts.ccd.sdk.doctoolkit.PdfPart;
import uk.gov.hmcts.ccd.sdk.doctoolkit.PdfRequest;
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
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The final decision notice the parties are sent: the notice followed by its guidance. The issuing
 * event {@link #submit schedules} a task that joins the two, then puts the joined document on the
 * case and schedules its notifications in a system event.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FinalDecisionNotice {

    public static final String JOINED_EVENT = "system-join-final-decision-notice";

    public static final TaskDescriptor<Join> DESCRIPTOR = TaskDescriptor.of("final-decision-join", Join.class);

    /**
     * The notice to join, as the issuing event saved it.
     */
    public record Join(long caseReference, String noticeUrl, String noticeFilename) {
    }

    private static final String GUIDANCE = "final-decision/Final-decision-guidance.pdf";

    private final SchedulerClient schedulerClient;
    private final DocToolkit docToolkit;
    private final SystemEventExecutor systemEvents;
    private final DocumentsService documentsService;
    private final CaseRepository<CaseData, State> cases;
    private final FinalDecisionNotificationTask notifications;

    private final byte[] guidance = readGuidance();

    /**
     * Schedules the joining of {@code notice} with the guidance. Called in the issuing event, so
     * nothing is scheduled if the event does not save.
     */
    public void submit(long caseReference, Document notice) {
        schedulerClient.scheduleIfNotExists(DESCRIPTOR
            .instance(UUID.randomUUID().toString())
            .data(new Join(caseReference, notice.getUrl(), notice.getFilename()))
            .scheduledTo(Instant.now()));
    }

    @Bean
    public CustomTask<Join> finalDecisionJoin() {
        return Tasks.custom(DESCRIPTOR)
            .onFailure(notifications.retrying())
            .execute((taskInstance, executionContext) -> {
                join(UUID.fromString(taskInstance.getId()), taskInstance.getData());
                return new CompletionHandler.OnCompleteRemove<>();
            });
    }

    /**
     * Joins and stores the document with no transaction open, then records it in one system event:
     * the document on the case and a notification scheduled for each party, or neither. A stored
     * document that is never attached is deleted by CDAM.
     */
    void join(UUID key, Join join) {
        long caseReference = join.caseReference();
        DocToolkit.Stored stored;
        try {
            stored = docToolkit.renderAndStore(request(join), caseReference);
        } catch (DocToolkitException e) {
            if (e.isTransient()) {
                throw e;
            }
            log.error("Final decision {} for case {} could not be made and was not sent", key, caseReference, e);
            return;
        }

        systemEvents.execute(caseReference, key, context -> {
            documentsService.buildAndSaveNewDocumentEntity(stored.uploaded().document(), caseReference,
                DocumentType.TRIBUNAL_DIRECTION, CaseDocumentType.FINAL_DECISION_WITH_GUIDANCE);

            CaseData caseData = cases.find(caseReference)
                .orElseThrow(() -> new IllegalStateException("Case " + caseReference + " not found"))
                .data();
            recipients(caseData).forEach(party -> notifications.schedule(key, caseReference, party));
            // Last, as it cannot be rolled back.
            docToolkit.attach(stored, caseReference);
            return SystemEventResult.withoutStateTransition(JOINED_EVENT, "Final decision notice joined");
        });
        log.info("Final decision {} for case {} saved and its notifications scheduled", key, caseReference);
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

    private PdfRequest request(Join join) {
        String name = Optional.ofNullable(join.noticeFilename()).orElse("Final-decision-notice")
            .replaceAll("(?i)\\.pdf$", "");
        return PdfRequest.builder("Final decision notice")
            .fileName(name + "-with-guidance.pdf")
            .document(Document.builder().url(join.noticeUrl()).filename(join.noticeFilename()).build())
            .document(PdfPart.builder(DocSource.bytes(guidance, "Final-decision-guidance.pdf", "application/pdf"))
                .title("Final decision guidance")
                .build())
            .category(DocumentType.TRIBUNAL_DIRECTION.getCategory())
            .classification(Classification.RESTRICTED)
            .build();
    }

    private static byte[] readGuidance() {
        try (InputStream in = new ClassPathResource(GUIDANCE).getInputStream()) {
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read " + GUIDANCE, e);
        }
    }
}
