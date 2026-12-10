package uk.gov.hmcts.sptribs.caseworker.event.page;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.LanguagePreference;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.common.ccd.CcdPageConfiguration;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;
import uk.gov.hmcts.sptribs.document.CaseDataDocumentService;
import uk.gov.hmcts.sptribs.document.content.DecisionWithoutHearingTemplateContent;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import static uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil.issueDecisionWithoutHearingShowConditions;
import static uk.gov.hmcts.sptribs.document.DocumentConstants.FINAL_DECISION_FILE;

@Component
@RequiredArgsConstructor
public class IssueDecisionWithoutHearingFooter implements CcdPageConfiguration {

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final CaseDataDocumentService caseDataDocumentService;
    private final DecisionWithoutHearingTemplateContent decisionWithoutHearingTemplateContent;
    private final HttpServletRequest request;

    @Override
    public void addTo(PageBuilder pageBuilder) {
        pageBuilder.page("issueDecisionWithoutHearingAddDocumentFooter", this::midEvent)
            .pageLabel("Document footer")
            .label("LabelIssueDecisionWithoutHearingAddDocumentFooter",
                """
                    Decision Notice Signature

                    Confirm the Role and Surname of the person who made this decision - this will be added
                     to the bottom of the generated decision notice. E.g. 'Tribunal Judge Farrelly'
                    """)
            .pageShowConditions(issueDecisionWithoutHearingShowConditions())
            .mandatory(CaseData::getDecisionSignature)
            .done();
    }

    public AboutToStartOrSubmitResponse<CaseData, State> midEvent(CaseDetails<CaseData, State> details,
                                                                  CaseDetails<CaseData, State> detailsBefore) {
        final CaseData caseData = details.getData();
        final CaseIssueFinalDecision finalDecision = caseData.getCaseIssueFinalDecision();
        final Long caseId = details.getId();
        final String filename = FINAL_DECISION_FILE + LocalDateTime.now().format(FORMATTER);

        final Document decisionDocument = caseDataDocumentService.renderDocument(
            decisionWithoutHearingTemplateContent.apply(caseData, caseId),
            caseId,
            finalDecision.getDecisionTemplate().getId(),
            LanguagePreference.ENGLISH,
            filename,
            request
        );

        finalDecision.setFinalDecisionDraft(decisionDocument);

        return AboutToStartOrSubmitResponse.<CaseData, State>builder()
            .data(caseData)
            .build();
    }
}
