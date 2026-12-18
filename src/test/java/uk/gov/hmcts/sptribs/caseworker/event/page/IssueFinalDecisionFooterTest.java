package uk.gov.hmcts.sptribs.caseworker.event.page;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.netty.http.server.HttpServerRequest;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.ccd.sdk.api.callback.AboutToStartOrSubmitResponse;
import uk.gov.hmcts.sptribs.caseworker.model.CaseIssueFinalDecision;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.DecisionTemplate;
import uk.gov.hmcts.sptribs.ciccase.model.State;
import uk.gov.hmcts.sptribs.common.ccd.PageBuilder;
import uk.gov.hmcts.sptribs.document.CaseDataDocumentService;
import uk.gov.hmcts.sptribs.document.content.DecisionTemplateContent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class IssueFinalDecisionFooterTest {

    @InjectMocks
    private IssueFinalDecisionFooter issueFinalDecisionFooter;

    @Mock
    private CaseDataDocumentService caseDataDocumentService;

    @Mock
    private DecisionTemplateContent finalDecisionTemplateContent;

    @Mock
    private HttpServerRequest httpServerRequest;

    @Mock(answer = Answers.RETURNS_DEEP_STUBS)
    private PageBuilder pageBuilder;

    @Test
    void shouldAddIssueFinalDecisionFooterPage() {
        issueFinalDecisionFooter.addTo(pageBuilder);
        verify(pageBuilder.page(eq("issueFinalDecisionAddDocumentFooter"), any()).pageLabel("Document footer"))
            .label("LabelIssueFinalDecisionAddDocumentFooter",
                    """
                        Decision Notice Signature
                
                        Confirm the Role and Surname of the person who made this decision - this will be added
                         to the bottom of the generated decision notice. E.g. 'Tribunal Judge Farrelly'
                        """
            );
    }

    @Test
    void shouldReturnErrorsIfNoNotificationPartySelected() {
        //Given
        final CaseIssueFinalDecision caseIssueFinalDecision = new CaseIssueFinalDecision();
        caseIssueFinalDecision.setDecisionTemplate(DecisionTemplate.ELIGIBILITY);
        final CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        final CaseData caseData = CaseData.builder()
                .caseIssueFinalDecision(caseIssueFinalDecision)
                .build();
        caseDetails.setData(caseData);

        //When
        AboutToStartOrSubmitResponse<CaseData, State> response = issueFinalDecisionFooter.midEvent(caseDetails, caseDetails);

        //Then
        assertThat(response.getErrors()).isNull();
    }

}