package uk.gov.hmcts.sptribs.caseworker.event.page;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.ccd.sdk.type.Document;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueDecisionWithoutHearing;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.LanguagePreference;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.document.CaseDataDocumentService;
import uk.gov.hmcts.sptribs.document.content.DecisionTemplateContent;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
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

    private static final LocalDate TODAY = LocalDate.of(2026, 5, 15);

    private IssueDecisionWithoutHearingFooter footer;

    @Mock
    private CaseDataDocumentService caseDataDocumentService;
    @Mock
    private DecisionTemplateContent templateContent;
    @Mock
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        Clock fixedClock = Clock.fixed(
            TODAY.atStartOfDay(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault()
        );
        footer = new IssueDecisionWithoutHearingFooter(
            fixedClock,
            caseDataDocumentService,
            templateContent,
            request
        );
    }

    @Test
    void shouldRenderNoHearingContentIntoDecisionDraft() {
        final CaseIssueDecisionWithoutHearing decision = new CaseIssueDecisionWithoutHearing();
        decision.setTemplate(DecisionTemplate.ELIGIBILITY);
        final CaseData caseData = CaseData.builder().caseIssueDecisionWithoutHearing(decision).build();
        final CaseDetails<CaseData, State> details = new CaseDetails<>();
        details.setId(TEST_CASE_ID);
        details.setData(caseData);

        final Map<String, Object> content = Map.of("recordHearingVenueName", "In chambers");
        final Document rendered = Document.builder().url("url").filename("decision.pdf").build();
        when(templateContent.applyWithoutHearing(caseData, TEST_CASE_ID)).thenReturn(content);
        when(caseDataDocumentService.renderDocument(eq(content), eq(TEST_CASE_ID),
            eq(DecisionTemplate.ELIGIBILITY.getId()), eq(LanguagePreference.ENGLISH), anyString(), any()))
            .thenReturn(rendered);

        final AboutToStartOrSubmitResponse<CaseData, State> response = footer.midEvent(details, details);

        assertThat(response.getErrors()).isNull();
        assertThat(response.getData().getCaseIssueDecisionWithoutHearing().getDraft()).isEqualTo(rendered);
    }

    @Test
    void shouldShowFooterOnlyOnTemplateRoute() {
        assertThat(issueDecisionWithoutHearingShowConditions())
            .containsEntry("issueDecisionWHFooter",
                "caseIssueDecisionWithoutHearingNoticeOption = \"Create from a template\"");
    }
}
