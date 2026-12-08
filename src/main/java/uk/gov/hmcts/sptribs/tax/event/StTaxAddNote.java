package uk.gov.hmcts.sptribs.tax.event;

import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CCDConfig;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.ConfigBuilder;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.ListValue;
import uk.gov.hmcts.sptribs.ciccase.model.UserRole;
import uk.gov.hmcts.sptribs.tax.model.StTaxCaseData;
import uk.gov.hmcts.sptribs.tax.model.StTaxNote;
import uk.gov.hmcts.sptribs.tax.model.StTaxState;

import java.time.LocalDate;

import static uk.gov.hmcts.sptribs.ciccase.model.access.Permissions.CREATE_READ_UPDATE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.ADMIN;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.JUDGE;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.REGISTRAR;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.actors;
import static uk.gov.hmcts.sptribs.tax.event.StTaxEvents.unchanged;

/**
 * {@code add-note} — a note on the case, in any state, without changing it.
 *
 * <p>A note with no date is dated today.
 */
@Component
public class StTaxAddNote implements CCDConfig<StTaxCaseData, StTaxState, UserRole> {

    @Override
    public void configure(final ConfigBuilder<StTaxCaseData, StTaxState, UserRole> configBuilder) {
        configBuilder.event("add-note")
            .forAllStates()
            .name("Add note")
            .description("Add a note to the case")
            .aboutToSubmitCallback(this::aboutToSubmit)
            .grant(CREATE_READ_UPDATE, actors(ADMIN, REGISTRAR, JUDGE))
            .fields()
            .page("addNotePage")
                .pageLabel("Add note")
                .list(StTaxCaseData::getNotes)
                    .optional(StTaxNote::getDate)
                    .mandatory(StTaxNote::getAuthor)
                    .mandatory(StTaxNote::getNote)
                    .done()
            .done();
    }

    public AboutToStartOrSubmitResponse<StTaxCaseData, StTaxState> aboutToSubmit(
        final CaseDetails<StTaxCaseData, StTaxState> details,
        final CaseDetails<StTaxCaseData, StTaxState> beforeDetails) {

        final StTaxCaseData data = details.getData();
        if (data.getNotes() != null) {
            final LocalDate today = LocalDate.now();
            data.getNotes().stream()
                .map(ListValue::getValue)
                .filter(note -> note != null && note.getDate() == null)
                .forEach(note -> note.setDate(today));
        }
        return unchanged(data);
    }
}
