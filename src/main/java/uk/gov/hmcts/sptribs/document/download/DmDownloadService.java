package uk.gov.hmcts.sptribs.document.download;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.reform.authorisation.generators.AuthTokenGenerator;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.services.cdam.CaseDocumentClientApi;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DmDownloadService {

    private final CaseDocumentClientApi caseDocumentClientApi;
    private final DmStoreDownloadClient dmStoreDownloadClient;
    private final AuthTokenGenerator authTokenGenerator;
    private final IdamService idamService;
    private final DocumentManagementConfiguration documentManagementConfiguration;

    public byte[] downloadDocument(String userAuth, String documentUrl) {
        String cleanUrl = documentUrl.replaceAll("/binary$", "");
        UUID documentId = UUID.fromString(cleanUrl.substring(cleanUrl.lastIndexOf('/') + 1));

        try {
            ResponseEntity<byte[]> response = caseDocumentClientApi.getDocumentBinary(
                userAuth, authTokenGenerator.generate(), documentId);
            if (response != null && response.getBody() != null) {
                return response.getBody();
            }
        } catch (FeignException e) {
            log.warn("CDAM download failed for {}, falling back to DM Store", documentId, e);
        }
        String userId = idamService.retrieveUser(userAuth).getUserInfo().getUid();

        //
        //            ResponseEntity<byte[]> response = dmStoreDownloadClient.downloadBinary(
        //                authTokenGenerator.generate(),
        //                userId,
        //                String.join(",", documentManagementConfiguration.getUserRoles()),
        //                "RESTRICTED",
        //                documentId);

        ResponseEntity<byte[]> response = dmStoreDownloadClient.downloadBinaryUserToken(
            userAuth,
            authTokenGenerator.generate(),
            userId,
            String.join(",", documentManagementConfiguration.getUserRoles()),
            documentId);
        if (response == null || response.getBody() == null) {
            throw new IllegalStateException("Empty response for document " + documentId);
        }
        return response.getBody();
    }
}

