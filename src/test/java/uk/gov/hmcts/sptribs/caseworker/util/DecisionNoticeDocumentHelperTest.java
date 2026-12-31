package uk.gov.hmcts.sptribs.caseworker.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessException;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.common.repositories.exception.document.DocumentSaveException;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.document.model.OrderDecisionUploadCICDocument;
import uk.gov.hmcts.sptribs.document.service.DocumentsService;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static uk.gov.hmcts.sptribs.caseworker.util.DecisionNoticeDocumentHelper.persistDecisionDocument;
import static uk.gov.hmcts.sptribs.caseworker.util.DecisionNoticeDocumentHelper.resolveDocumentForPersistence;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;

@ExtendWith(MockitoExtension.class)
class DecisionNoticeDocumentHelperTest {

    @Mock
    private DocumentsService documentsService;

    @Test
    void shouldPreferUploadedDocumentAndSetItsCategory() {
        final Document uploadedLink = Document.builder().url("uploaded").filename("uploaded.pdf").build();
        final OrderDecisionUploadCICDocument uploaded = OrderDecisionUploadCICDocument.builder()
            .documentLink(uploadedLink)
            .build();
        final Document draft = Document.builder().url("draft").build();

        assertThat(resolveDocumentForPersistence(uploaded, draft)).contains(uploadedLink);
        assertThat(uploadedLink.getCategoryId()).isEqualTo(DocumentType.TRIBUNAL_DIRECTION.getCategory());
    }

    @Test
    void shouldUseDraftWhenNoUploadedDocumentLink() {
        final Document draft = Document.builder().url("draft").build();
        final OrderDecisionUploadCICDocument uploadedWithoutLink = OrderDecisionUploadCICDocument.builder().build();

        assertThat(resolveDocumentForPersistence(null, draft)).contains(draft);
        assertThat(resolveDocumentForPersistence(uploadedWithoutLink, draft)).contains(draft);
    }

    @Test
    void shouldReturnEmptyWhenNoDocument() {
        assertThat(resolveDocumentForPersistence(null, null)).isEmpty();
    }

    @Test
    void shouldSaveDocumentAsTribunalDirection() {
        final Document document = Document.builder().url("url").filename("file.pdf").build();
        final List<String> errors = new ArrayList<>();

        persistDecisionDocument(documentsService, document, TEST_CASE_ID, CaseDocumentType.FINAL_DECISION, errors);

        verify(documentsService).buildAndSaveNewDocumentEntity(
            document, TEST_CASE_ID, DocumentType.TRIBUNAL_DIRECTION, CaseDocumentType.FINAL_DECISION);
        assertThat(errors).isEmpty();
    }

    @Test
    void shouldAddErrorWhenSaveFails() {
        final Document document = Document.builder().url("url").filename("file.pdf").build();
        final List<String> errors = new ArrayList<>();
        final DataAccessException cause = new DataAccessException("db error") {};
        doThrow(new DocumentSaveException("Error saving document entity to database", cause))
            .when(documentsService).buildAndSaveNewDocumentEntity(
                document, TEST_CASE_ID, DocumentType.TRIBUNAL_DIRECTION, CaseDocumentType.DECISION);

        persistDecisionDocument(documentsService, document, TEST_CASE_ID, CaseDocumentType.DECISION, errors);

        assertThat(errors).containsExactly("Error saving document with filename: file.pdf");
    }
}
