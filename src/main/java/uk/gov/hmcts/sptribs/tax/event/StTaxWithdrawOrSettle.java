package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxClosure;
import uk.gov.hmcts.sptribs.tax.model.StTaxDisposal;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.util.EnumSet;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.close;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Closed;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Decided;

/**
 * {@code withdraw-or-settle} — from any open state to Closed. A case can be withdrawn or
 * settled at any time before it is decided.
 */
@Component
public class StTaxWithdrawOrSettle implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("withdraw-or-settle")
            .forStateTransition(EnumSet.complementOf(EnumSet.of(Decided, Closed)), Closed)
            .name("Withdraw or settle")
            .description("Close the case because it was withdrawn or settled")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("withdrawOrSettlePage")
                .pageLabel("Withdraw or settle")
                .complex(StTaxCaseData::getClosure)
                    .mandatory(StTaxClosure::getWithdrawOrSettle)
                    .optional(StTaxClosure::getDetails)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        if (data.getClosure().getWithdrawOrSettle() == null) {
            return reject(data, "Say whether the case was withdrawn or settled");
        }
        return close(data, switch (data.getClosure().getWithdrawOrSettle()) {
            case WITHDRAWN -> StTaxDisposal.WITHDRAWN;
            case SETTLED -> StTaxDisposal.SETTLED;
        }, null);
    }
}
