package uk.gov.hmcts.sptribs.document.download;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.UUID;

@FeignClient(name = "dm-store-download", url = "${document_management.url}")
public interface DmStoreDownloadClient {

    @GetMapping("/documents/{documentId}/binary")
    ResponseEntity<byte[]> downloadBinary(
        @RequestHeader("ServiceAuthorization") String serviceAuth,
        @RequestHeader("user-id") String userId,
        @RequestHeader("user-roles") String userRoles,
        @RequestHeader("classification") String classification,
        @PathVariable("documentId") UUID documentId);

    @GetMapping("/documents/{documentId}/binary")
    ResponseEntity<byte[]> downloadBinaryUserToken(
        @RequestHeader(HttpHeaders.AUTHORIZATION) String authorisation,
        @RequestHeader("ServiceAuthorization") String serviceAuth,
        @RequestHeader("user-id") String userId,
        @RequestHeader("user-roles") String userRoles,
        @PathVariable("documentId") UUID documentId);
}
