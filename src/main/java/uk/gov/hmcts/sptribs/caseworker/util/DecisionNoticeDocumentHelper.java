package uk.gov.hmcts.sptribs.caseworker.util;

import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.common.repositories.exception.document.DocumentSaveException;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;

import java.util.List;
import java.util.Optional;

import static uk.gov.hmcts.sptribs.caseworker.util.MessageUtil.handleDocumentException;

/**
 * Shared document handling for the events that issue decision notices.
 */
public final class DecisionNoticeDocumentHelper {

    private DecisionNoticeDocumentHelper() {
    }

    /**
     * Chooses which decision notice document to persist: the uploaded document if present,
     * otherwise the document generated from a template, otherwise none.
     * An uploaded document is given the tribunal direction category.
     *
     * @param uploaded       the document uploaded by the user, may be null
     * @param generatedDraft the document generated from a template, may be null
     * @return the document to persist, or empty if there is none
     */
    public static Optional<Document> resolveDocumentForPersistence(OrderDecisionUploadCICDocument uploaded,
                                                                   Document generatedDraft) {
        if (uploaded != null && uploaded.getDocumentLink() != null) {
            final Document uploadedDocument = uploaded.getDocumentLink();
            uploadedDocument.setCategoryId(DocumentType.TRIBUNAL_DIRECTION.getCategory());
            return Optional.of(uploadedDocument);
        }
        return Optional.ofNullable(generatedDraft);
    }

    /**
     * Saves a decision notice document to the case documents table as a tribunal direction.
     * A failure to save is added to the errors list instead of being thrown.
     *
     * @param documentsService the service used to save the document
     * @param document         the document to save
     * @param caseId           the case reference
     * @param type             the case document type, e.g. decision or final decision
     * @param errors           the list that any save error is added to
     */
    public static void persistDecisionDocument(DocumentsService documentsService,
                                               Document document,
                                               Long caseId,
                                               CaseDocumentType type,
                                               List<String> errors) {
        try {
            documentsService.buildAndSaveNewDocumentEntity(document, caseId, DocumentType.TRIBUNAL_DIRECTION, type);
        } catch (DocumentSaveException e) {
            errors.add(handleDocumentException(document, e.getMessage()));
        }
    }
}
