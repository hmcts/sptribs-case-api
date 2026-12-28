package uk.gov.hmcts.sptribs.ciccase;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.CaseView;
import uk.gov.hmcts.ccd.sdk.CaseViewRequest;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.casetype.CriminalInjuriesCompensationData;
import uk.gov.hmcts.sptribs.common.repositories.CorrespondenceRepository;
import uk.gov.hmcts.sptribs.common.repositories.DocumentsRepository;
import uk.gov.hmcts.sptribs.document.model.CaseDocumentType;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.document.service.CaseDocumentTypesCache;
import uk.gov.hmcts.sptribs.notification.model.Correspondence;
import uk.gov.hmcts.sptribs.notification.persistence.CorrespondenceEntity;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Primary
@RequiredArgsConstructor
public class CicCaseView implements CaseView<CriminalInjuriesCompensationData, State> {

    private final CorrespondenceRepository correspondenceRepository;

    private final DocumentsRepository documentsRepository;

    private final CaseDocumentTypesCache caseDocumentTypesCache;

    @Override
    public CriminalInjuriesCompensationData getCase(CaseViewRequest<State> request,
                                                   CriminalInjuriesCompensationData blobCase) {
        // Invoked whenever CCD needs to load a case.
        // Load up any additional data or perform transformations as needed.
        List<ListValue<Correspondence>> correspondences = buildCorrespondence(request.caseRef());
        blobCase.setCorrespondence(correspondences);
        blobCase.setFinalDecisionWithGuidance(latestFinalDecisionWithGuidance(request.caseRef()));
        return blobCase;
    }

    private Document latestFinalDecisionWithGuidance(long caseRef) {
        return documentsRepository.findFirstByCaseReferenceNumberAndCaseDocumentTypeIdOrderBySavedAtDesc(
                caseRef, caseDocumentTypesCache.getId(CaseDocumentType.FINAL_DECISION_WITH_GUIDANCE))
            .map(entity -> Document.builder()
                .url(entity.getDocumentUrl())
                .filename(entity.getDocumentFilename())
                .binaryUrl(entity.getDocumentBinaryUrl())
                .categoryId(DocumentType.TRIBUNAL_DIRECTION.getCategory())
                .build())
            .orElse(null);
    }

    private List<ListValue<Correspondence>> buildCorrespondence(long caseRef) {
        List<ListValue<Correspondence>> correspondences = new ArrayList<>();
        AtomicInteger listValueIndex = new AtomicInteger(0);

        for (CorrespondenceEntity correspondenceEntity :
            correspondenceRepository.findAllByCaseReferenceNumberOrderBySentOnDesc(caseRef)) {
            Document correspondenceDocument = Document.builder()
                .url(correspondenceEntity.getDocumentUrl())
                .filename(correspondenceEntity.getDocumentFilename())
                .binaryUrl(correspondenceEntity.getDocumentBinaryUrl())
                .categoryId(DocumentType.CORRESPONDENCE.getCategory())
                .build();

            Correspondence correspondence = Correspondence.builder()
                .sentOn(correspondenceEntity.getSentOn().atZoneSameInstant(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("d MMM yyyy HH:mm")))
                .from(correspondenceEntity.getSentFrom())
                .to(correspondenceEntity.getSentTo())
                .documentUrl(correspondenceDocument)
                .correspondenceType(correspondenceEntity.getCorrespondenceType())
                .build();

            ListValue<Correspondence> correspondenceListValue = new ListValue<>();
            correspondenceListValue.setId(String.valueOf(listValueIndex.incrementAndGet()));
            correspondenceListValue.setValue(correspondence);
            correspondences.add(correspondenceListValue);
        }
        return correspondences;
    }
}
