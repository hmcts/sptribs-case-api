package uk.gov.hmcts.sptribs.caseworker.event;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.EventMetadata;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.FlagDetail;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.reform.ccd.client.model.SubmittedCallbackResponse;
import uk.gov.hmcts.sptribs.caseworker.util.CaseFlagsUtil;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;

import java.time.LocalDateTime;

import static uk.gov.hmcts.sptribs.caseworker.util.EventConstants.CASEWORKER_UPDATE_LANGUAGE_PREFERENCE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_ADMIN;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_HEARING_CENTRE_TEAM_LEADER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_RESPONDENT;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_CASEWORKER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_SENIOR_JUDGE;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.ST_CIC_WA_CONFIG_USER;
import static uk.gov.hmcts.sptribs.ciccase.model.UserRole.SUPER_USER;
import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;

@Component
@Slf4j
public class CaseworkerUpdateLanguagePreference implements CCDConfig<CaseData, State, UserRole> {

    private static final String LANGUAGE_PREFERENCE_ERROR = "Error selecting language preference";

    @Override
    public void configure(final ConfigBuilder<CaseData, State, UserRole> configBuilder) {
        new PageBuilder(configBuilder
                .event(CASEWORKER_UPDATE_LANGUAGE_PREFERENCE)
                .forAllStates()
                .name("Welsh: Update lang. preference")
                .description("Welsh: Update lang. preference")
                .showSummary()
                .aboutToSubmitCallback(this::aboutToSubmit)
                .submittedCallback(this::submitted)
                .grant(CREATE_READ_UPDATE, SUPER_USER, ST_CIC_CASEWORKER, ST_CIC_SENIOR_CASEWORKER,
                        ST_CIC_HEARING_CENTRE_ADMIN, ST_CIC_HEARING_CENTRE_TEAM_LEADER, ST_CIC_SENIOR_JUDGE,
                        ST_CIC_RESPONDENT, ST_CIC_WA_CONFIG_USER)
                .grantHistoryOnly(ST_CIC_JUDGE)
                .publishToCamunda())
                .page("updateLangPreference")
                .pageLabel("Update language preference")
                .mandatory(CaseData::getCyLanguagePreference);
    }

    public AboutToStartOrSubmitResponse<CaseData, State> aboutToSubmit(CaseDetails<CaseData, State> details,
                                                                       CaseDetails<CaseData, State> beforeDetails) {
        CaseData caseData = details.getData();

        String updatedPreferenceSummary = "";
        if (caseData.getCyLanguagePreference() == YesOrNo.YES) {
            updatedPreferenceSummary = "Welsh and English language preference selected";
        } else if (caseData.getCyLanguagePreference() == YesOrNo.NO) {
            updatedPreferenceSummary = "English language preference selected";
        } else {
            updatedPreferenceSummary = LANGUAGE_PREFERENCE_ERROR;
        }

        final ListValue<FlagDetail> existingWelshFlag =
            CaseFlagsUtil.WELSH_FLAG_MANAGER.mergeFlagsPreserveOriginalId(caseData, beforeDetails.getData());
        if (caseData.getCyLanguagePreference() == YesOrNo.YES) {
            CaseFlagsUtil.WELSH_FLAG_MANAGER.applyCaseFlag(caseData, existingWelshFlag);
        } else if (caseData.getCyLanguagePreference() == YesOrNo.NO) {
            if (existingWelshFlag != null && existingWelshFlag.getValue() != null) {
                existingWelshFlag.getValue().setStatus("Inactive");
                existingWelshFlag.getValue().setDateTimeModified(LocalDateTime.now());
            }
        }

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
                .data(details.getData())
                .eventMetadata(EventMetadata.builder().summary(updatedPreferenceSummary).build())
                .build();
    }

    public SubmittedCallbackResponse submitted(CaseDetails<CaseData, State> details,
                                               CaseDetails<CaseData, State> beforeDetails) {
        CaseData caseData = details.getData();
        String updatedPreference = "";
        if (caseData.getCyLanguagePreference() == YesOrNo.YES) {
            updatedPreference = "Welsh and English";
        } else if (caseData.getCyLanguagePreference() == YesOrNo.NO) {
            updatedPreference = "English";
        } else {
            return SubmittedCallbackResponse.builder()
                    .confirmationHeader("# " + LANGUAGE_PREFERENCE_ERROR)
                    .build();
        }

        return SubmittedCallbackResponse.builder()
                .confirmationHeader("# Language preference updated to " + updatedPreference)
                .build();
    }
}
