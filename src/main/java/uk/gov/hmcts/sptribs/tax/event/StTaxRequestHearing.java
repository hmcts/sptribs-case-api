package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxHearingMode;
import uk.gov.hmcts.sptribs.tax.model.StTaxHearingPreference;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.AwaitingDecision;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

/**
 * {@code request-hearing} — AwaitingDecision to ReadyToList.
 *
 * <p>A default paper case is decided on the papers unless a party asks for a hearing. The
 * appellant's request puts it into the listing queue. Only offered on the default paper track:
 * other tracks are already heard.
 */
@Component
public class StTaxRequestHearing implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("request-hearing")
            .forStateTransition(AwaitingDecision, ReadyToList)
            .name("Request hearing")
            .description("The appellant asks for an oral hearing of a paper case")
            .showCondition("catTrack=\"DEFAULT_PAPER\"")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("requestHearingPage")
                .pageLabel("Request a hearing")
                .complex(StTaxCaseData::getHearingPreference)
                    .mandatory(StTaxHearingPreference::getRequestedDate)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        data.getHearingPreference().setPreference(StTaxHearingMode.ORAL);
        data.getHearingPreference().setAskedForHearing(YesOrNo.YES);
        return moveTo(data, ReadyToList);
    }
}
