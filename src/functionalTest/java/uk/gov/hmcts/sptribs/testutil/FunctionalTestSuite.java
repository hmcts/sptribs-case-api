package uk.gov.hmcts.sptribs.testutil;

import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import io.restassured.RestAssured;
import io.restassured.response.Response;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import uk.gov.hmcts.reform.ccd.client.CoreCaseDataApi;
import uk.gov.hmcts.reform.ccd.client.model.CallbackRequest;
import uk.gov.hmcts.reform.ccd.client.model.CaseDataContent;
import uk.gov.hmcts.reform.ccd.client.model.CaseDetails;
import uk.gov.hmcts.reform.ccd.client.model.Event;
import uk.gov.hmcts.reform.ccd.client.model.StartEventResponse;
import uk.gov.hmcts.reform.ccd.document.am.model.Classification;
import uk.gov.hmcts.reform.ccd.document.am.model.DocumentUploadRequest;
import uk.gov.hmcts.reform.ccd.document.am.util.InMemoryMultipartFile;
import uk.gov.hmcts.sptribs.caseworker.util.EventConstants;
import uk.gov.hmcts.sptribs.cdam.model.Document;
import uk.gov.hmcts.sptribs.cdam.model.UploadResponse;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.DssCaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.common.ccd.CcdJurisdiction;
import uk.gov.hmcts.sptribs.common.ccd.CcdServiceCode;
import uk.gov.hmcts.sptribs.common.config.AppsConfig;
import uk.gov.hmcts.sptribs.document.model.DocumentType;
import uk.gov.hmcts.sptribs.idam.IdamService;
import uk.gov.hmcts.sptribs.services.cdam.CaseDocumentClientApi;
import uk.gov.hmcts.sptribs.systemupdate.service.CcdSearchService;
import uk.gov.hmcts.sptribs.testutil.data.CaseCorrespondencesFTDataManager;
import uk.gov.hmcts.sptribs.testutil.data.CaseDocumentsFTDataManager;
import uk.gov.hmcts.sptribs.testutil.data.CorrespondenceDocumentFTDataManager;
import uk.gov.hmcts.sptribs.testutil.data.FunctionalTestDataManager;
import uk.gov.hmcts.sptribs.util.AppsUtil;
import wiremock.org.eclipse.jetty.util.ajax.JSON;

import java.io.IOException;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.lang.System.getenv;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.http.HttpHeaders.CONTENT_TYPE;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_CONTACT_PARTIES;
import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_CREATE_CASE;
import static uk.gov.hmcts.sptribs.common.config.ControllerConstants.SERVICE_AUTHORIZATION;
import static uk.gov.hmcts.sptribs.controllers.model.DssCaseDataRequest.convertDssCaseDataToRequest;
import static uk.gov.hmcts.sptribs.testutil.FunctionalTestConstants.DOC_TABLE_REFERENCE_ARRAY;

@ActiveProfiles("functional")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class FunctionalTestSuite {

    private static final LocalDateTime LOCAL_DATE_TIME = LocalDateTime.of(2021, 4, 28, 1, 0);
    private static final Logger log = LoggerFactory.getLogger(FunctionalTestSuite.class);

    protected static final ClassPathResource DRAFT_ORDER_FILE =
        new ClassPathResource("files/DRAFT :Order--[Subject Name]--26-04-2024 10:09:12.pdf");

    @Value("${test-url}")
    protected String testUrl;

    @Autowired
    protected IdamTokenGenerator idamTokenGenerator;

    @Autowired
    protected IdamService idamService;

    @Autowired
    protected ServiceAuthenticationGenerator serviceAuthenticationGenerator;

    @Autowired
    protected CoreCaseDataApi coreCaseDataApi;

    @Autowired
    protected CcdSearchService searchService;

    @Autowired
    protected CaseDocumentClientApi caseDocumentClientApi;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected AppsConfig appsConfig;

    @Autowired
    protected FunctionalTestDataManager functionalTestDataManager;

    @Autowired
    protected CaseCorrespondencesFTDataManager caseCorrespondencesFTDataManager;

    @Autowired
    protected CorrespondenceDocumentFTDataManager correspondenceDocumentFTDataManager;

    @Autowired
    protected CaseDocumentsFTDataManager caseDocumentsFTDataManager;

    protected CaseDetails createCaseInCcd(boolean createCaseWithIdamAccessEmail) {
        return createCaseInCcd(createCaseWithIdamAccessEmail, Map.of());
    }

    protected CaseDetails createCaseInCcd(boolean createCaseWithIdamAccessEmail, Map<String, Object> additionalCaseData) {
        String caseworkerToken = idamTokenGenerator.generateIdamTokenForCaseworker();
        String s2sTokenForCaseApi = serviceAuthenticationGenerator.generate();
        String caseworkerUserId = idamTokenGenerator.getUserInfoFor(caseworkerToken).getUid();
        StartEventResponse startEventResponse = startEventForCreateCase(caseworkerToken, s2sTokenForCaseApi, caseworkerUserId);

        Map<String, Object> caseData = new HashMap<>(additionalCaseData);
        if (createCaseWithIdamAccessEmail) {
            caseData.put("cicCaseEmail", "sptribsauto-citizen@mailinator.com");
            caseData.put("cicCaseAddress", Map.of("PostCode", "SW1A 1AA"));
        }

        CaseDataContent caseDataContent = CaseDataContent.builder()
            .eventToken(startEventResponse.getToken())
            .event(Event.builder()
                .id(CASEWORKER_CREATE_CASE)
                .summary("Create draft case")
                .description("Create draft case for functional tests")
                .build())
            .data(caseData)
            .build();

        CaseDetails createdCase = submitNewCase(caseDataContent, caseworkerToken, s2sTokenForCaseApi, caseworkerUserId);
        functionalTestDataManager.addReference(createdCase.getId());

        return createdCase;
    }

    private StartEventResponse startEventForCreateCase(String caseworkerToken, String s2sToken, String caseworkerUserId) {
        // not including in try catch to fail fast the method
        return coreCaseDataApi.startForCaseworker(
            caseworkerToken,
            s2sToken,
            caseworkerUserId,
            CcdJurisdiction.CRIMINAL_INJURIES_COMPENSATION.getJurisdictionId(),
            CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName(),
            CASEWORKER_CREATE_CASE
        );
    }

    private CaseDetails submitNewCase(CaseDataContent caseDataContent, String solicitorToken, String s2sToken, String solicitorUserId) {
        // not including in try catch to fast fail the method
        return coreCaseDataApi.submitForCaseworker(
            solicitorToken,
            s2sToken,
            solicitorUserId,
            CcdJurisdiction.CRIMINAL_INJURIES_COMPENSATION.getJurisdictionId(),
            CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName(),
            true,
            caseDataContent
        );
    }

    protected Response triggerCallback(Map<String, Object> caseData, String eventId, String url, boolean createTestDocument)
        throws IOException, SQLException {

        return triggerCallback(caseData, eventId, url, true, createTestDocument);
    }

    private Response triggerCallback(Map<String, Object> caseData,
                                     String eventId,
                                     String url,
                                     boolean createCase,
                                     boolean createTestDocument) throws IOException, SQLException {

        Long testCaseRef = 1234567890123456L;
        boolean createCaseForSubmittedOrAboutToSubmitEvent =
            createCase && (TestConstants.SUBMITTED_URL.equals(url) || TestConstants.ABOUT_TO_SUBMIT_URL.equals(url));

        CaseDetails createdCase = null;
        if (createTestDocument || createCaseForSubmittedOrAboutToSubmitEvent) {
            if (eventId.contains(CASEWORKER_CONTACT_PARTIES)) {
                createdCase = createCaseInCcd(true);
            } else {
                createdCase = createCaseInCcd(false);
            }
            CaseData formatter = CaseData.builder().build();
            testCaseRef = createdCase.getId();
            caseData.put("hyphenatedCaseRef", formatter.formatCaseRef(testCaseRef));
        }

        if (createTestDocument) {
            generateAndSetUuidInCaseDataAndDB(caseData, testCaseRef, "2");
        }

        if (createCaseForSubmittedOrAboutToSubmitEvent) {
            return triggerCallback(caseData, eventId, url, testCaseRef);
        }

        CallbackRequest request = CallbackRequest
            .builder()
            .eventId(eventId)
            .caseDetailsBefore(
                CaseDetails
                    .builder()
                    .id(testCaseRef)
                    .data(caseData)
                    .createdDate(LOCAL_DATE_TIME)
                    .caseTypeId(CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName())
                    .build())
            .caseDetails(
                CaseDetails
                    .builder()
                    .id(testCaseRef)
                    .data(caseData)
                    .createdDate(LOCAL_DATE_TIME)
                    .caseTypeId(CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName())
                    .build()
            )
            .build();

        return triggerCallback(request, url);
    }

    protected Response triggerCallback(Map<String, Object> caseData, String eventId, String url, Long caseId) throws IOException {
        CallbackRequest request = CallbackRequest
            .builder()
            .eventId(eventId)
            .caseDetailsBefore(
                CaseDetails
                    .builder()
                    .id(caseId)
                    .data(caseData)
                    .createdDate(LOCAL_DATE_TIME)
                    .caseTypeId(CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName())
                    .build())
            .caseDetails(
                CaseDetails
                    .builder()
                    .id(caseId)
                    .data(caseData)
                    .createdDate(LOCAL_DATE_TIME)
                    .caseTypeId(CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName())
                    .build()
            )
            .build();

        return triggerCallback(request, url);
    }

    protected Response triggerCallback(Map<String, Object> caseData, String eventId, String url, State state) throws IOException {
        CallbackRequest request = CallbackRequest
            .builder()
            .eventId(eventId)
            .caseDetailsBefore(
                CaseDetails
                    .builder()
                    .id(1234567890123456L)
                    .data(caseData)
                    .createdDate(LOCAL_DATE_TIME)
                    .caseTypeId(CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName())
                    .state(state.getName())
                    .build()
            )
            .caseDetails(
                CaseDetails
                    .builder()
                    .id(1234567890123456L)
                    .data(caseData)
                    .createdDate(LOCAL_DATE_TIME)
                    .caseTypeId(CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName())
                    .state(state.getName())
                    .build()
            )
            .build();

        return triggerCallback(request, url);
    }

    protected Response triggerCallback(Map<String, Object> caseData, Map<String, Object> caseDataBefore,
                                       String eventId, String url) throws IOException {
        CallbackRequest request = CallbackRequest
            .builder()
            .eventId(eventId)
            .caseDetailsBefore(
                CaseDetails
                    .builder()
                    .id(1234567890123456L)
                    .data(caseDataBefore)
                    .createdDate(LOCAL_DATE_TIME)
                    .caseTypeId(CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName())
                    .build()
            )
            .caseDetails(
                CaseDetails
                    .builder()
                    .id(1234567890123456L)
                    .data(caseData)
                    .createdDate(LOCAL_DATE_TIME)
                    .caseTypeId(CcdServiceCode.ST_CIC.getCaseType().getCaseTypeName())
                    .build()
            )
            .build();

        return triggerCallback(request, url);
    }

    protected Response triggerCallback(CallbackRequest request, String url) {
        return RestAssured
            .given()
            .relaxedHTTPSValidation()
            .baseUri(testUrl)
            .header(CONTENT_TYPE, APPLICATION_JSON_VALUE)
            .header(SERVICE_AUTHORIZATION, serviceAuthenticationGenerator.generateCcdDataToken())
            .header(AUTHORIZATION, idamTokenGenerator.generateIdamTokenForSolicitor())
            .body(request)
            .when()
            .post(url);
    }

    protected Response triggerCallbackWithoutPersistedCase(Map<String, Object> caseData, String eventId, String url)
        throws IOException, SQLException {
        return triggerCallback(caseData, eventId, url, false, false);
    }

    protected CaseData getCaseData(Map<String, Object> data) {
        return objectMapper.convertValue(data, CaseData.class);
    }

    protected long createAndSubmitCitizenCaseAndGetCaseReference() {
        return createAndSubmitCitizenCaseAndGetCaseDetails().getId();
    }

    protected CaseDetails createAndSubmitCitizenCaseAndGetCaseDetails() {
        CaseData caseData = getCaseDataWithDssData();
        CaseDetails caseDetails = createCitizenCase();

        return updateCitizenCase(EventConstants.CITIZEN_CIC_SUBMIT_CASE, caseDetails.getId(),caseData);
    }

    protected CaseDetails updateCitizenCase(String eventId, Long caseId, CaseData caseData) {
        final String citizenToken = idamTokenGenerator.generateIdamTokenForCitizen();
        final String userId = idamService.retrieveUser(citizenToken).getUserInfo().getUid();
        AppsConfig.AppsDetails details = AppsUtil.getExactAppsDetails(appsConfig, caseData.getDssCaseData());

        final StartEventResponse startEventResponse = coreCaseDataApi.startEventForCitizen(
            citizenToken,
            serviceAuthenticationGenerator.generate(),
            userId,
            details.getJurisdiction(),
            details.getCaseType(),
            String.valueOf(caseId),
            eventId
        );
        final String eventToken = startEventResponse.getToken();

        final CaseDataContent caseDataContent = CaseDataContent.builder()
            .data(convertDssCaseDataToRequest(caseData.getDssCaseData()))
            .event(Event.builder().id(eventId).build())
            .eventToken(eventToken)
            .build();

        return coreCaseDataApi.submitEventForCitizen(
            citizenToken,
            serviceAuthenticationGenerator.generate(),
            userId,
            details.getJurisdiction(),
            details.getCaseType(),
            String.valueOf(caseId),
            true,
            caseDataContent
        );
    }

    protected CaseData getCaseDataWithDssData() {
        return CaseData.builder()
            .dssCaseData(getDssCaseData())
            .build();
    }

    protected DssCaseData getDssCaseData() {
        return DssCaseData.builder()
            .subjectFullName("Test Name")
            .subjectDateOfBirth(LocalDate.of(1990, 1, 1))
            .subjectEmailAddress("test@email.com")
            .subjectContactNumber("07123412345")
            .caseTypeOfApplication("CIC")
            .build();
    }

    private CaseDetails createCitizenCase() {
        final String citizenToken = idamTokenGenerator.generateIdamTokenForCitizen();
        final String userId = idamService.retrieveUser(citizenToken).getUserInfo().getUid();
        final AppsConfig.AppsDetails appsDetails = AppsUtil.getExactAppsDetails(this.appsConfig, getDssCaseData());
        final StartEventResponse createEventResponse = coreCaseDataApi.startForCitizen(
            citizenToken,
            serviceAuthenticationGenerator.generate(),
            userId,
            appsDetails.getJurisdiction(),
            appsDetails.getCaseType(),
            appsDetails.getEventIds().getCreateEvent()
        );

        final String createEventResponseToken = createEventResponse.getToken();

        final CaseDataContent caseDataContent = CaseDataContent.builder()
            .data(convertDssCaseDataToRequest(getDssCaseData()))
            .event(uk.gov.hmcts.reform.ccd.client.model.Event.builder().id(appsDetails.getEventIds().getCreateEvent()).build())
            .eventToken(createEventResponseToken)
            .build();
        CaseDetails createdCase = coreCaseDataApi.submitForCitizen(
            citizenToken,
            serviceAuthenticationGenerator.generate(),
            userId,
            appsDetails.getJurisdiction(),
            appsDetails.getCaseType(),
            true,
            caseDataContent
        );
        functionalTestDataManager.addReference(createdCase.getId());
        return createdCase;
    }

    protected void checkAndUpdateDraftOrderDocument(Map<String, Object> caseData, long caseReference) throws SQLException, IOException {
        generateAndSetUuidInCaseDataAndDB(caseData, caseReference, "4");
    }

    protected Long saveTestBundleDocuments(Map<String, Object> caseData) throws SQLException, IOException {
        final CaseDetails caseDetails = createCaseInCcd(true);
        final Long appealId = caseDetails.getId();
        caseDetails.setData(caseData);
        generateAndSetUuidInCaseDataAndDB(caseData, appealId, "9");
        return appealId;
    }

    protected UploadResponse uploadTestDocumentIfMissing(String documentId, ClassPathResource resource) {
        if (!checkDocumentExists(documentId)) {
            return uploadTestDocument(resource, resource.getFilename().split("\\.")[0] + "_" + UUID.randomUUID() + ".pdf");
        }
        return null;
    }

    private boolean checkDocumentExists(String documentId) {
        final String serviceToken = serviceAuthenticationGenerator.generate();
        final String userToken = idamTokenGenerator.generateIdamTokenForSystemUser();

        try {
            ResponseEntity<Document> documentResponse =
                caseDocumentClientApi.getDocument(userToken, serviceToken, UUID.fromString(documentId));
            return documentResponse.getStatusCode().is2xxSuccessful();
        } catch (FeignException.NotFound exception) {
            log.info("Document {} not found", documentId);
            return false;
        } catch (FeignException feignException) {
            log.info("Feign exception {}", feignException.getMessage());
            return false;
        }
    }

    private UploadResponse uploadTestDocument(ClassPathResource resource, String filename) {
        log.debug("Uploading FT test document");
        final List<AppsConfig.AppsDetails> appDetails = appsConfig.getApps();
        if (!appDetails.isEmpty() && appDetails.getFirst() != null) {
            final String caseType = appsConfig.getApps().getFirst().getCaseType();
            final String jurisdiction = appsConfig.getApps().getFirst().getJurisdiction();
            try {
                final InMemoryMultipartFile inMemoryMultipartFile =
                    new InMemoryMultipartFile(filename, resource.getContentAsByteArray());

                final DocumentUploadRequest documentUploadRequest =
                    new DocumentUploadRequest(Classification.RESTRICTED.toString(),
                        caseType,
                        jurisdiction,
                        List.of(inMemoryMultipartFile));

                final String serviceToken = serviceAuthenticationGenerator.generate();
                final String userToken = idamTokenGenerator.generateIdamTokenForSystemUser();

                return caseDocumentClientApi.uploadDocuments(userToken, serviceToken, documentUploadRequest);
            } catch (IOException ioException) {
                log.error("Failed to upload test document due to {}", ioException.toString());
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private void updateOrderTemplate(Document document, Map<String, Object> caseData) {
        Map<String, Object> orderTemplateIssued = (Map<String, Object>) caseData.get("cicCaseOrderTemplateIssued");
        if (orderTemplateIssued != null) {
            orderTemplateIssued.put("document_url", document.links.self.href);
            orderTemplateIssued.put("document_filename", document.originalDocumentName);
            orderTemplateIssued.put("document_binary_url", document.links.binary.href);
        }
        caseData.put("cicCaseOrderTemplateIssued", orderTemplateIssued);

        List<Map<String, Object>> draftOrderList = (List<Map<String, Object>>) caseData.get("cicCaseDraftOrderCICList");
        if (draftOrderList != null && !draftOrderList.isEmpty()) {
            Map<String, Object> firstItem = draftOrderList.getFirst();
            Map<String, Object> value = (Map<String, Object>) firstItem.get("value");
            if (value != null) {
                Map<String, Object> templateGeneratedDocument = (Map<String, Object>) value.get("templateGeneratedDocument");
                if (templateGeneratedDocument != null) {
                    templateGeneratedDocument.put("document_url", document.links.self.href);
                    templateGeneratedDocument.put("document_filename", document.originalDocumentName);
                    templateGeneratedDocument.put("document_binary_url", document.links.binary.href);
                }
                value.put("templateGeneratedDocument", templateGeneratedDocument);
            }
        }
        caseData.put("cicCaseDraftOrderCICList", draftOrderList);
    }

    private void generateAndSetUuidInCaseDataAndDB(Map<String, Object> caseData, Long testCaseRef,
                                                   String caseDocumentTypeId) throws SQLException, IOException {
        String caseDataJsonString = JSON.getDefault().toJSON(caseData);
        final String env = getenv().getOrDefault("S2S_URL_BASE", "aat");
        if (env.equals("demo") || env.equals("ithc")) {
            caseDataJsonString = caseDataJsonString.replace("aat", env);
        }

        Pattern placeholderPattern = Pattern.compile("\\$\\{UUID(\\d+)}");
        Matcher matcher = placeholderPattern.matcher(caseDataJsonString);
        Map<String, String> placeholdersAndUuids = new HashMap<>();
        String assignedPlaceholder = "";

        String documentTypeName = getDocumentTypeFromCaseDocumentTypeId(caseDocumentTypeId);
        ClassPathResource testFileResource = new ClassPathResource("data/sample_file.pdf");
        String filename = testFileResource.getFilename().split("\\.")[0] + "_" + UUID.randomUUID() + ".pdf";
        if (caseDocumentTypeId.equals("4")) {
            testFileResource = DRAFT_ORDER_FILE;
            filename = testFileResource.getFilename();
        }
        Timestamp savedAt = Timestamp.valueOf(LocalDateTime.now());

        while (matcher.find()) {
            String placeholder = matcher.group();
            if (placeholder.equals(assignedPlaceholder)) {
                continue;
            }

            String uuid = placeholdersAndUuids.get(placeholder);

            if (caseDocumentTypeId.equals("9")) {
                Map<String, Timestamp> filenameAndTimestamp = getTimestampAndFilenameForBundleDocument(placeholder);
                filename = filenameAndTimestamp.keySet().iterator().next();
                savedAt = filenameAndTimestamp.get(filename);
            }

            if (uuid == null) {
                Document testDocument = uploadTestDocument(testFileResource, filename).getDocuments().getFirst();
                uuid = testDocument.links.self.href.split("/documents/")[1];
                placeholdersAndUuids.put(placeholder, uuid);
                if (caseDocumentTypeId.equals("4")) {
                    updateOrderTemplate(testDocument, caseData);
                }
                CaseDocumentsFTDataManager.saveTestDocumentEntity(testCaseRef, testDocument.links.self.href,
                    testDocument.originalDocumentName, documentTypeName, caseDocumentTypeId, savedAt);
                log.info("Document uploaded: {}", testDocument);
            }
            assignedPlaceholder = placeholder;
        }

        for (Map.Entry<String, String> placeholderAndUuid : placeholdersAndUuids.entrySet()) {
            caseDataJsonString = caseDataJsonString.replace(placeholderAndUuid.getKey(), placeholderAndUuid.getValue());
        }

        caseData.clear();
        caseData.putAll(CaseDataUtil.caseDataFromString(caseDataJsonString));
    }

    @BeforeAll
    void setUpDataManager() {
        functionalTestDataManager.connectToDB();
    }

    private String getDocumentTypeFromCaseDocumentTypeId(String caseDocumentTypeId) {
        return switch (caseDocumentTypeId) {
            case "1", "2" -> DocumentType.APPLICATION_FORM.name();
            case "3", "4" -> DocumentType.TRIBUNAL_DIRECTION.name();
            case "9" -> null;
            default -> "InvalidType";
        };
    }

    private Map<String, Timestamp> getTimestampAndFilenameForBundleDocument(String placeholder) {
        switch (placeholder) {
            case "${UUID1}" -> {
                return Map.of("1-cicBundle.pdf", Timestamp.valueOf("2024-06-11 12:00:00.000"));
            }
            case "${UUID2}" -> {
                return Map.of("2-cicBundle.pdf", Timestamp.valueOf("2024-06-10 12:00:00.000"));
            }
            case "${UUID3}" -> {
                return Map.of("3-cicBundle.pdf", Timestamp.valueOf("2024-06-09 12:00:00.000"));
            }
            default -> {
                return Map.of();
            }
        }
    }

    @AfterEach
    void tearDownDataManager() throws SQLException {
        RuntimeException cleanupFailure = null;
        for (long reference : functionalTestDataManager.getTestReferences()) {
            try {
                functionalTestDataManager.clearDownDatabase(reference);
            } catch (SQLException | RuntimeException exception) {
                if (cleanupFailure == null) {
                    cleanupFailure = new IllegalStateException("Functional test case cleanup failed for case reference: "
                        + reference + ": " + exception.getMessage(), exception);
                } else {
                    cleanupFailure.addSuppressed(exception);
                }
            }
        }
        functionalTestDataManager.deleteCaseDocConstants(DOC_TABLE_REFERENCE_ARRAY);
        if (cleanupFailure != null) {
            throw cleanupFailure;
        }
    }

    @AfterAll
    void closeDBConnection() {
        RuntimeException cleanupFailure = null;
        try {
            //delete link between docs and correspondence first
            correspondenceDocumentFTDataManager.deleteCorrespondenceDocuments(functionalTestDataManager.getTestReferences());
            functionalTestDataManager.clearDownSearchProjections();
        } catch (RuntimeException exception) {
            cleanupFailure = new IllegalStateException("Functional test search projection cleanup failed", exception);
        } finally {
            functionalTestDataManager.closeAll();
        }
        if (cleanupFailure != null) {
            throw cleanupFailure;
        }
    }
}
