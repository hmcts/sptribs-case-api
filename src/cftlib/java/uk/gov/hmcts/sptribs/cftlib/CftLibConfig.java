package uk.gov.hmcts.sptribs.cftlib;

import org.apache.commons.io.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.DefaultResourceLoader;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.CCDDefinitionGenerator;
import uk.gov.hmcts.rse.ccd.lib.api.CFTLib;
import uk.gov.hmcts.rse.ccd.lib.api.CFTLibConfigurer;
import uk.gov.hmcts.sptribs.common.ccd.CcdServiceCode;

import java.io.File;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class CftLibConfig implements CFTLibConfigurer {

    private static final String BUILD_DEFINITIONS = "build/definitions/";
    @Value("Submitted")
    String state;

    @Autowired
    CCDDefinitionGenerator configWriter;

    @Override
    public void configure(CFTLib lib) throws Exception {

        List<String> roleList = List.of("caseworker",
            "caseworker-st_cic",
            "caseworker-st_cic-caseworker",
            "pui-case-manager",
            "jrd-admin");

        List<String> nonRentsOfficeHolderBase = roleList.stream()
            .filter(role -> !"caseworker-st_cic-caseworker".equals(role))
            .toList();

        Map<String, List<String>> users = Map.of(
            "TEST_CASE_WORKER_USER@mailinator.com", roleList,
            "TEST_SOLICITOR@mailinator.com", roleList,
            // The citizen-facing journeys need a citizen to sign in as. Without
            // one, only caseworker paths are exercisable locally.
            "TEST_CITIZEN_USER@mailinator.com", List.of("citizen"),
            // One per StNonRents actor, so each step of the Non-Rents process can be walked
            // as the role that owns it. The legal officer and judge are built without
            // caseworker-st_cic-caseworker, which StNonRents grants as an admin role.
            "nonrents-admin@mailinator.com", withRole(roleList, "caseworker-st_cic-hearing-centre-admin"),
            "nonrents-lo@mailinator.com", withRole(nonRentsOfficeHolderBase, "caseworker-st_cic-senior-caseworker"),
            "nonrents-judge@mailinator.com", withRole(nonRentsOfficeHolderBase, "caseworker-st_cic-judge"),
            // The same three StTax actors, named for the Tax demo: the legal officer acts as
            // the Tax Chamber's registrar.
            "tax-caseworker@mailinator.com", withRole(roleList, "caseworker-st_cic-hearing-centre-admin"),
            "tax-legal-officer@mailinator.com", withRole(nonRentsOfficeHolderBase, "caseworker-st_cic-senior-caseworker"),
            "tax-judge@mailinator.com", withRole(nonRentsOfficeHolderBase, "caseworker-st_cic-judge"));

        // CCD data-store's own service user. Not a person: ccd-data-store-api
        // authenticates as this account to call the definition store and to
        // resolve case-type metadata while handling a request, taking the
        // username from `idam.data-store.system-user.username` (default
        // `data.store.idam.system.user@gmail.com`).
        //
        // The IDAM simulator only issues tokens for accounts it has been told
        // about, so without this seeding its `POST /o/token` answers 401 and
        // every case *creation* fails with a Feign 401 — while the preceding
        // event-trigger GET still returns 200, because that leg runs entirely
        // as the calling user. That asymmetry is why the symptom looks like a
        // problem with the POST body rather than a missing account.
        lib.createIdamUser("data.store.idam.system.user@gmail.com",
            "caseworker", "caseworker-st_cic", "ccd-import");

        for (Map.Entry<String, List<String>> p : users.entrySet()) {
            lib.createIdamUser(p.getKey(), p.getValue().toArray(new String[0]));
            // CCD needs a profile row per (user, jurisdiction, case type), so
            // every user gets one for every case type this service registers.
            for (CcdServiceCode serviceCode : CcdServiceCode.values()) {
                lib.createProfile(p.getKey(), serviceCode.getJurisdiction().getJurisdictionId(),
                    serviceCode.getCaseType().getCaseTypeName(), state);
            }
        }

        lib.createRoles(
            "caseworker-sptribs-superuser",
            "caseworker-sptribs-systemupdate",
            "caseworker-sptribs",
            "caseworker-st_cic",
            "caseworker-sptribs-cic-districtjudge",
            "caseworker-sptribs-cic-respondent",
            "caseworker",
            "solicitor",
            "pui-case-manager",
            "pui-finance-manager",
            "pui-organisation-manager",
            "pui-user-manager",
            "jrd-admin",
            "caseworker-st_cic-caseworker",
            "caseworker-st_cic-senior-caseworker",
            "caseworker-st_cic-hearing-centre-admin",
            "caseworker-st_cic-hearing-centre-team-leader",
            "caseworker-st_cic-senior-judge",
            "caseworker-st_cic-judge",
            "caseworker-st_cic-respondent",
            "caseflags-admin",
            "caseflags-viewer",
            "citizen",
            "caseworker-wa-task-configuration",
            "GS_profile",
            "caseworker-ras-validation",
            "non-respondent-user"
        );

        ResourceLoader resourceLoader = new DefaultResourceLoader();
        String json = IOUtils.toString(resourceLoader.getResource("classpath:cftlib-am-role-assignments.json")
            .getInputStream(), Charset.defaultCharset());
        lib.configureRoleAssignments(json);

        configWriter.generateAllCaseTypesToJSON(new File(BUILD_DEFINITIONS));
        // One definition directory per case type, named after the case type id.
        for (CcdServiceCode serviceCode : CcdServiceCode.values()) {
            lib.importJsonDefinition(new File(BUILD_DEFINITIONS + serviceCode.getCaseType().getCaseTypeName()));
        }
    }

    private static List<String> withRole(List<String> roles, String extraRole) {
        List<String> result = new ArrayList<>(roles);
        result.add(extraRole);
        return result;
    }

}
