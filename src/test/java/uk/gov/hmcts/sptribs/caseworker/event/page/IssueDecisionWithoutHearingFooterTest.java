package uk.gov.hmcts.sptribs.caseworker.event.page;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.LanguagePreference;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.document.CaseDataDocumentService;
import uk.gov.hmcts.sptribs.document.content.DecisionWithoutHearingTemplateContent;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static uk.gov.hmcts.sptribs.caseworker.util.PageShowConditionsUtil.issueDecisionWithoutHearingShowConditions;
import static uk.gov.hmcts.sptribs.testutil.TestConstants.TEST_CASE_ID;

@ExtendWith(MockitoExtension.class)
class IssueDecisionWithoutHearingFooterTest {

    @InjectMocks
    private IssueDecisionWithoutHearingFooter footer;

    @Mock
    private CaseDataDocumentService caseDataDocumentService;

    @Mock
    private DecisionWithoutHearingTemplateContent decisionWithoutHearingTemplateContent;

    @Mock
    private HttpServletRequest request;

    @Test
    void shouldRenderNoHearingContentIntoFinalDecisionDraft() {
        final CaseIssueFinalDecision finalDecision = new CaseIssueFinalDecision();
        finalDecision.setDecisionTemplate(DecisionTemplate.ELIGIBILITY);
        final CaseData caseData = CaseData.builder().caseIssueFinalDecision(finalDecision).build();
        final CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setId(TEST_CASE_ID);
        details.setData(caseData);

        final Map<String, Object> content = Map.of("recordHearingVenueName", "In chambers");
        final Document rendered = Document.builder().url("url").filename("decision.pdf").build();
        when(decisionWithoutHearingTemplateContent.apply(caseData, TEST_CASE_ID)).thenReturn(content);
        when(caseDataDocumentService.renderDocument(eq(content), eq(TEST_CASE_ID),
            eq(DecisionTemplate.ELIGIBILITY.getId()), eq(LanguagePreference.ENGLISH), anyString(), any()))
            .thenReturn(rendered);

        final AboutToStartOrSubmitResponse<CaseData, State> response = footer.midEvent(details, details);

        assertThat(response.getErrors()).isNull();
        assertThat(response.getData().getCaseIssueFinalDecision().getFinalDecisionDraft()).isEqualTo(rendered);
    }

    @Test
    void shouldShowFooterOnlyOnTemplateRoute() {
        assertThat(issueDecisionWithoutHearingShowConditions())
            .containsEntry("issueDecisionWithoutHearingAddDocumentFooter",
                "caseIssueFinalDecisionFinalDecisionNotice = \"Create from a template\"");
    }
}
