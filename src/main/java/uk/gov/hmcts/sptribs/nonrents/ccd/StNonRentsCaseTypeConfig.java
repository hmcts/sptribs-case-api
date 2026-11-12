package uk.gov.hmcts.sptribs.nonrents.ccd;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.CcdServiceCode;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsCaseData;
import uk.gov.hmcts.sptribs.nonrents.model.StNonRentsState;

import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.CREATOR;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.SUPER_USER;
import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;

/**
 * Root CCD config for the Non-Rents case type.
 *
 * <p>The only place this case type calls {@code caseType()} and {@code jurisdiction()}; both
 * come from {@link CcdServiceCode}, so registration is one enum constant there and one in
 * {@code CcdCaseType}.
 *
 * <p>Like SEND, it stays in the existing {@code ST_CIC} jurisdiction and reuses its roles:
 * hearing centre admin and caseworker do the administration, the senior caseworker stands in
 * for the legal officer, and the judge gives directions and decides.
 */
@Component
public class StNonRentsCaseTypeConfig implements CCDConfig<StNonRentsCaseData, StNonRentsState, UserRole> {

    private static final CcdServiceCode SERVICE_CODE = CcdServiceCode.ST_NON_RENTS;

    @Override
    public void configure(final ConfigBuilder<StNonRentsCaseData, StNonRentsState, UserRole> configBuilder) {
        configBuilder.caseType(
            SERVICE_CODE.getCaseType().getCaseTypeName(),
            SERVICE_CODE.getCaseType().getCaseTypeAcronym(),
            SERVICE_CODE.getCaseType().getDescription());

        configBuilder.jurisdiction(
            SERVICE_CODE.getJurisdiction().getJurisdictionId(),
            SERVICE_CODE.getJurisdiction().getJurisdictionName(),
            SERVICE_CODE.getCcdServiceDescription());

        // sptribs is registered decentralised, so CCD routes this case type's callbacks and
        // its data to the case API rather than storing it itself.
        configBuilder.setCallbackHost(System.getenv().getOrDefault("CASE_API_URL", "http://localhost:4013"));

        for (StNonRentsState state : StNonRentsState.values()) {
            configBuilder.grant(
                state,
                CREATE_READ_UPDATE,
                SUPER_USER,
                ST_CIC_CASEWORKER,
                ST_CIC_SENIOR_CASEWORKER,
                ST_CIC_HEARING_CENTRE_ADMIN,
                ST_CIC_JUDGE,
                CREATOR);
        }
    }
}
