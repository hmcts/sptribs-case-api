package uk.gov.hmcts.sptribs.caseworker.event.page;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.ccd.sdk.api.CaseDetails;
import uk.gov.hmcts.sptribs.caseworker.service.OrderService;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.ciccase.model.State;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DraftOrderFooterTest {

    @InjectMocks
    private DraftOrderFooter draftOrderFooter;

    @Mock
    private OrderService orderService;

    private final SimpleDateFormat simpleDateFormat = new SimpleDateFormat("dd-MM-yyyy HH:mm:ss", Locale.ENGLISH);

    @Test
    void shouldAddFooterSuccessfully() throws ParseException {
        CaseDetails<CaseData, State> caseDetails = new CaseDetails<>();
        CaseData caseData = CaseData.builder().build();
        caseDetails.setData(caseData);

        when(orderService.generateOrderFile(eq(caseDetails.getData()), eq(caseDetails.getId()), anyString())).thenReturn(caseData);

        long before = System.currentTimeMillis() / 1000 * 1000;
        var response = draftOrderFooter.midEvent(caseDetails, caseDetails);
        long after = System.currentTimeMillis();

        assertThat(response.getData()).isEqualTo(caseData);
        ArgumentCaptor<String> date = ArgumentCaptor.forClass(String.class);
        verify(orderService).generateOrderFile(eq(caseDetails.getData()), eq(caseDetails.getId()), date.capture());
        assertThat(simpleDateFormat.parse(date.getValue()).getTime()).isBetween(before, after);
    }
}
