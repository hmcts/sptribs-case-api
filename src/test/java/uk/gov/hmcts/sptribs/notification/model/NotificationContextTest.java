package uk.gov.hmcts.sptribs.notification.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.sptribs.ciccase.model.CaseData;
import uk.gov.hmcts.sptribs.notification.PartiesNotification;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationContextTest {

    private static final String CASE_REFERENCE = "1616-5914-0147-3378";

    @Mock
    private PartiesNotification notification;

    private final CaseData caseData = CaseData.builder().build();

    @Test
    void forNotificationShouldCarryTheDocumentsTheNotificationAttaches() {
        final Map<String, String> documents = Map.of("TribunalOrder", "documentId");
        when(notification.getUploadedDocuments(caseData)).thenReturn(documents);

        final NotificationContext context = NotificationContext.forNotification(caseData, CASE_REFERENCE, notification);

        assertThat(context.getUploadedDocuments()).isEqualTo(documents);
    }

    @Test
    void forNotificationShouldHaveNoDocumentsWhenNotificationAttachesNone() {
        when(notification.getUploadedDocuments(caseData)).thenReturn(null);

        final NotificationContext context = NotificationContext.forNotification(caseData, CASE_REFERENCE, notification);

        assertThat(context.getUploadedDocuments()).isNull();
    }

    @Test
    void forNotificationShouldTreatEmptyDocumentsAsNone() {
        when(notification.getUploadedDocuments(caseData)).thenReturn(Map.of());

        final NotificationContext context = NotificationContext.forNotification(caseData, CASE_REFERENCE, notification);

        assertThat(context.getUploadedDocuments()).isNull();
    }

    @Test
    void forNotificationShouldStillBuildContextWhenDocumentsCannotBeDetermined() {
        when(notification.getUploadedDocuments(caseData)).thenThrow(new IllegalStateException("no document"));

        final NotificationContext context = NotificationContext.forNotification(caseData, CASE_REFERENCE, notification);

        assertThat(context.getUploadedDocuments()).isNull();
        assertThat(context.getCaseReference()).isEqualTo(CASE_REFERENCE);
        verify(notification).buildCorrespondenceParties(any(NotificationContext.class));
    }
}
