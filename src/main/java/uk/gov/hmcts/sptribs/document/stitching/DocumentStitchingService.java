package uk.gov.hmcts.sptribs.document.stitching;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.multipdf.PDFMergerUtility;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.reform.ccd.document.am.model.Classification;
import uk.gov.hmcts.reform.ccd.document.am.model.DocumentUploadRequest;
import uk.gov.hmcts.reform.ccd.document.am.util.InMemoryMultipartFile;
import uk.gov.hmcts.sptribs.cdam.model.UploadResponse;
import uk.gov.hmcts.sptribs.document.download.DmDownloadService;
import uk.gov.hmcts.sptribs.services.cdam.CaseDocumentClientApi;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static java.util.Collections.singletonList;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;

@Slf4j
@RequiredArgsConstructor
@Service
public class DocumentStitchingService {

    private final CaseDocumentClientApi caseDocumentClientApi;
    private final AuthTokenGenerator authTokenGenerator;
    private final HttpServletRequest request;
    private final DmDownloadService dmDownloadService;


    public byte[] stitchDocuments(String documentURL, String documentToBeStitchedURL) {

        try {
            String userAuth = request.getHeader(AUTHORIZATION);

            PDDocument document = Loader.loadPDF(dmDownloadService.downloadDocument(userAuth, documentURL));
            PDDocument documentToBeStitched = Loader.loadPDF(dmDownloadService.downloadDocument(userAuth, documentToBeStitchedURL));

            PDFMergerUtility stitchedDocument = new PDFMergerUtility();

            stitchedDocument.appendDocument(document, documentToBeStitched);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();

            document.save(outputStream);
            document.close();
            documentToBeStitched.close();

            return outputStream.toByteArray();

        } catch (IOException e) {
            log.info("ERROR APPENDING DOCUMENT {}", e.getMessage());
            throw new RuntimeException(e);
        }
    }

    public Document getStitchedDocument(String documentURL, String documentToBeStitchedURL, String stitchedDocumentFileName) {


        return upload(stitchDocuments(documentURL, documentToBeStitchedURL), stitchedDocumentFileName);
    }

    private DocumentUploadRequest buildUploadRequest(byte[] pdf, String fileName) {
        String pdfFileName = fileName.endsWith(".pdf") ? fileName : fileName + ".pdf";

        log.info("Uploading document with filename: {}", pdfFileName);
        final InMemoryMultipartFile inMemoryMultipartFile = new InMemoryMultipartFile(pdfFileName, pdf);


        return new DocumentUploadRequest(
            Classification.RESTRICTED.toString(),
            "CriminalInjuriesCompensation",
            "ST_CIC",
            singletonList(inMemoryMultipartFile)
        );
    }

    private Document toCcdDocument(UploadResponse response, String filename) {
        if (response == null || response.getDocuments() == null || response.getDocuments().isEmpty()) {
            throw invalidUploadResponse();
        }

        uk.gov.hmcts.sptribs.cdam.model.Document uploaded = response.getDocuments().getFirst();
        if (uploaded == null
            || uploaded.links == null
            || uploaded.links.self == null
            || uploaded.links.binary == null
            || org.apache.commons.lang3.StringUtils.isBlank(uploaded.links.self.href)
            || org.apache.commons.lang3.StringUtils.isBlank(uploaded.links.binary.href)) {
            throw invalidUploadResponse();
        }

        return Document.builder()
            .filename(filename)
            .url(uploaded.links.self.href)
            .binaryUrl(uploaded.links.binary.href)
            .build();
    }

    private Document upload(byte[] pdf, String fileName) {
        String serviceToken = authTokenGenerator.generate();
        String authorizationHeader = request.getHeader(AUTHORIZATION);

        UploadResponse response = caseDocumentClientApi.uploadDocuments(
            authorizationHeader,
            serviceToken,
            buildUploadRequest(pdf, fileName)
        );
        return toCcdDocument(response, fileName);
    }


    private IllegalStateException invalidUploadResponse() {
        return new IllegalStateException("CDAM returned an incomplete appended final decision document");
    }
}
