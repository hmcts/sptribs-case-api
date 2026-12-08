package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.YesOrNo;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxAppeal;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseKind;
import uk.gov.hmcts.sptribs.tax.model.StTaxPreAcceptance;
import uk.gov.hmcts.sptribs.tax.model.StTaxPreAcceptanceOutcome;
import uk.gov.hmcts.sptribs.tax.model.StTaxRepresentative;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;
import uk.gov.hmcts.sptribs.tax.model.StTaxTaxType;
import uk.gov.hmcts.sptribs.tax.model.StTaxTimeLimits;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.moveTo;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.observers;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.reject;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Accepted;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Received;
import static uk.gov.hmcts.sptribs.tax.model.StTaxState.Returned;

/**
 * {@code pre-acceptance-check} — Received to Accepted, or Returned.
 *
 * <p>The clerk works through the pre-acceptance checklist. An appeal that is incomplete cannot
 * be accepted: it is returned to the appellant with what is missing. Questions that do not
 * apply to this case are not asked, so they cannot block acceptance.
 */
@Component
public class StTaxPreAcceptanceCheck implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    private static final String HAS_REPRESENTATIVE = "repAuthorised=\"Yes\" OR repAuthorised=\"No\"";

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("pre-acceptance-check")
            .forStateTransition(Received, EnumSet.of(Accepted, Returned))
            .name("Pre-acceptance check")
            .description("Check the appeal or application is complete, then accept or return it")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN))
            .grantHistoryOnly(observers(ADMIN))
            .fields()
            .page("preAcceptancePage")
                .pageLabel("Pre-acceptance checklist")
                .complex(StTaxCaseData::getAppeal)
                    .readonly(StTaxAppeal::getCaseKind)
                    .readonly(StTaxAppeal::getTaxType)
                    .done()
                .complex(StTaxCaseData::getRepresentative)
                    .readonly(StTaxRepresentative::getName)
                    .readonly(StTaxRepresentative::getAuthorised)
                    .done()
                .complex(StTaxCaseData::getTimeLimits)
                    .readonly(StTaxTimeLimits::getDateLodged)
                    .readonly(StTaxTimeLimits::getLate)
                    .readonly(StTaxTimeLimits::getLateReasons, "tlLate=\"Yes\"")
                    .done()
                .complex(StTaxCaseData::getPreAcceptance)
                    .mandatory(StTaxPreAcceptance::getDecisionAttached, StTaxCreateCase.IS_APPEAL)
                    .mandatory(StTaxPreAcceptance::getRepProperlyAppointed, HAS_REPRESENTATIVE)
                    .mandatory(StTaxPreAcceptance::getInTime)
                    .mandatory(StTaxPreAcceptance::getLateReasonsProvided, "preInTime=\"No\"")
                    .mandatory(StTaxPreAcceptance::getHardshipDealtWith, StTaxCreateCase.IS_INDIRECT)
                    .mandatory(StTaxPreAcceptance::getOutcome)
                    .mandatory(StTaxPreAcceptance::getMissingInformation, "preOutcome=\"RETURN\"")
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        final StTaxPreAcceptance check = data.getPreAcceptance();

        if (check.getOutcome() == StTaxPreAcceptanceOutcome.RETURN) {
            if (check.getMissingInformation() == null || check.getMissingInformation().isBlank()) {
                return reject(data, "Say what is missing or incomplete, so the appellant can be told");
            }
            return moveTo(data, Returned);
        }
        if (check.getOutcome() == null) {
            return reject(data, "Choose whether to accept or return the appeal");
        }

        final List<String> problems = incompleteReasons(data);
        return problems.isEmpty() ? moveTo(data, Accepted) : reject(data, problems);
    }

    private static List<String> incompleteReasons(final StTaxCaseData data) {
        final StTaxPreAcceptance check = data.getPreAcceptance();
        final List<String> problems = new ArrayList<>();

        if (data.getAppeal().getCaseKind() == StTaxCaseKind.APPEAL && check.getDecisionAttached() == YesOrNo.NO) {
            problems.add("The decision appealed against is not attached. Return the appeal instead");
        }
        if (check.getRepProperlyAppointed() == YesOrNo.NO) {
            problems.add("The representative is not properly appointed. Return the appeal instead");
        }
        if (check.getInTime() == YesOrNo.NO && check.getLateReasonsProvided() != YesOrNo.YES) {
            problems.add("The appeal is late and gives no reasons. Return the appeal instead");
        }
        if (data.getAppeal().getTaxType() == StTaxTaxType.INDIRECT && check.getHardshipDealtWith() == YesOrNo.NO) {
            problems.add("Hardship has not been dealt with. Return the appeal instead");
        }
        return problems;
    }
}
