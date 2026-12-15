package uk.gov.hmcts.sptribs.notification.dispatcher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.sptribs.ciccase.model.NotificationParties;
import uk.gov.hmcts.sptribs.common.service.ContactPartiesService;
import uk.gov.hmcts.sptribs.notification.model.NotificationContext;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import static org.apache.commons.collections4.CollectionUtils.isEmpty;

@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDispatcher {
    private final ContactPartiesService contactPartiesService;

    public void sendToCorrespondenceParties(NotificationContext notificationContext) {
        if (isEmpty(notificationContext.getCorrespondenceParties())) {
            return;
        }

        notificationContext.getCorrespondenceParties().forEach(party -> {
            try {
                notificationPartiesConsumerMap.get(party).accept(notificationContext);
                notificationContext.getSent().add(party.getLabel());
            } catch (Exception e) {
                log.error("Error when attempting to send {} to {}.",
                    notificationContext.getNotification().getClass().getName(),
                    party.getLabel());
                notificationContext.getErrors().add(party.getLabel());
            }
        });
        linkCorrespondenceToDocuments(notificationContext);
    }

    private void linkCorrespondenceToDocuments(NotificationContext notificationContext) {
        if (notificationContext.getCorrespondenceIDs().isEmpty()) {
            return;
        }

        try {
            contactPartiesService.linkCorrespondenceIdsToDocuments(notificationContext.getCaseData(),
                notificationContext.getUploadedDocuments(), notificationContext.getCorrespondenceIDs());
        } catch (Exception e) {
            // The notifications have already been sent, so a linking failure must not be reported as a send failure.
            log.error("Notifications were sent by {} but correspondence could not be linked to documents.",
                notificationContext.getNotification().getClass().getName(), e);
        }
    }

    private final Map<NotificationParties, Consumer<NotificationContext>> notificationPartiesConsumerMap =
        new EnumMap<>(Map.of(
            NotificationParties.SUBJECT, this::sendToSubject,
            NotificationParties.RESPONDENT, this::sendToRespondent,
            NotificationParties.APPLICANT, this::sendToApplicant,
            NotificationParties.REPRESENTATIVE, this::sendToRepresentative,
            NotificationParties.TRIBUNAL, this::sendToTribunal
        ));

    /**
     * Notifications only return a correspondence id when they actually recorded correspondence carrying documents, so
     * a null id means there is nothing to link for that party.
     */
    private void addCorrespondenceId(NotificationContext context, String correspondenceId) {
        if (correspondenceId != null) {
            context.getCorrespondenceIDs().add(correspondenceId);
        }
    }

    private void sendToSubject(NotificationContext context) {
        if (context.getUploadedDocuments() != null) {
            addCorrespondenceId(context, context.getNotification().sendToSubject(
                context.getCaseData(),
                context.getCaseReference(),
                context.getUploadedDocuments()
            ));
        } else {
            context.getNotification().sendToSubject(
                context.getCaseData(),
                context.getCaseReference()
            );
        }
    }

    private void sendToRespondent(NotificationContext context) {
        if (context.getUploadedDocuments() != null) {
            addCorrespondenceId(context, context.getNotification().sendToRespondent(
                context.getCaseData(),
                context.getCaseReference(),
                context.getUploadedDocuments()
            ));
        } else {
            context.getNotification().sendToRespondent(
                context.getCaseData(),
                context.getCaseReference()
            );
        }
    }

    private void sendToApplicant(NotificationContext context) {
        if (context.getUploadedDocuments() != null) {
            addCorrespondenceId(context, context.getNotification().sendToApplicant(
                context.getCaseData(),
                context.getCaseReference(),
                context.getUploadedDocuments()
            ));
        } else {
            context.getNotification().sendToApplicant(
                context.getCaseData(),
                context.getCaseReference()
            );
        }
    }

    private void sendToRepresentative(NotificationContext context) {
        if (context.getUploadedDocuments() != null) {
            addCorrespondenceId(context, context.getNotification().sendToRepresentative(
                context.getCaseData(),
                context.getCaseReference(),
                context.getUploadedDocuments()
            ));
        } else {
            context.getNotification().sendToRepresentative(
                context.getCaseData(),
                context.getCaseReference()
            );
        }
    }

    private void sendToTribunal(NotificationContext context) {
        context.getNotification().sendToTribunal(
            context.getCaseData(),
            context.getCaseReference()
        );
    }
}
