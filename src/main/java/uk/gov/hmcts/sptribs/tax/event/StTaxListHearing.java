package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxListing;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTrack;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Listed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.ReadyToList;

/**
 * {@code list-hearing} — ReadyToList to Listed.
 *
 * <p>Records the listing the listing officer has made; the diary, panel and booking are not
 * modelled. On the basic track HMRC has no statement of case to file, so its bundle is due 14
 * days before the hearing.
 */
@Component
public class StTaxListHearing implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    static final int BUNDLE_DAYS_BEFORE_HEARING = 14;

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("list-hearing")
            .forStateTransition(ReadyToList, Listed)
            .name("List hearing")
            .description("Record the hearing date, venue and type")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("listHearingPage")
                .pageLabel("List hearing")
                .complex(StTaxCaseData::getListing)
                    .mandatory(StTaxListing::getHearingDate)
                    .mandatory(StTaxListing::getVenue)
                    .mandatory(StTaxListing::getHearingType)
                    .mandatory(StTaxListing::getTimeEstimate)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        if (data.getCategorisation().getTrack() == StTaxTrack.BASIC && data.getListing().getHearingDate() != null) {
            data.getCategorisation().setHmrcBundleDueDate(
                data.getListing().getHearingDate().minusDays(BUNDLE_DAYS_BEFORE_HEARING));
        }
        return moveTo(data, Listed);
    }
}
