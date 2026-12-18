package com.gepardec.mega.notification.adapter.inbound;

import com.gepardec.mega.monthend.domain.event.ClarificationCompletedEvent;
import com.gepardec.mega.monthend.domain.event.ClarificationCreatedEvent;
import com.gepardec.mega.monthend.domain.event.ClarificationDeletedEvent;
import com.gepardec.mega.monthend.domain.event.ZepMailProcessingFailedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.notification.application.port.outbound.NotificationMailPort;
import com.gepardec.mega.notification.domain.mail.ClarificationCompletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationCreatedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationDeletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationMail;
import com.gepardec.mega.notification.domain.mail.ClarificationMailContext;
import com.gepardec.mega.notification.domain.mail.MailRecipient;
import com.gepardec.mega.notification.domain.mail.ZepClarificationProcessingErrorMail;
import com.gepardec.mega.notification.domain.service.ClarificationMailRecipientPolicy;
import com.gepardec.mega.project.application.port.inbound.GetProjectQuery;
import com.gepardec.mega.project.application.port.inbound.GetProjectUseCase;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.user.application.port.inbound.GetUserQuery;
import com.gepardec.mega.user.application.port.inbound.GetUserUseCase;
import com.gepardec.mega.user.domain.model.User;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@ApplicationScoped
public class ClarificationLifecycleNotificationAdapter {

    private final NotificationMailPort notificationMailPort;
    private final GetUserUseCase getUserUseCase;
    private final GetProjectUseCase getProjectUseCase;
    private final ClarificationMailRecipientPolicy recipientPolicy;

    @Inject
    public ClarificationLifecycleNotificationAdapter(
            NotificationMailPort notificationMailPort,
            GetUserUseCase getUserUseCase,
            GetProjectUseCase getProjectUseCase,
            ClarificationMailRecipientPolicy recipientPolicy
    ) {
        this.notificationMailPort = notificationMailPort;
        this.getUserUseCase = getUserUseCase;
        this.getProjectUseCase = getProjectUseCase;
        this.recipientPolicy = recipientPolicy;
    }

    void onClarificationCreated(@Observes ClarificationCreatedEvent event) {
        MonthEndClarification clarification = event.clarification();
        Set<UserId> recipientIds = recipientPolicy.creationRecipients(clarification);
        if (recipientIds.isEmpty()) {
            Log.debugf("No recipients for clarification-created notification of clarification %s", clarification.id().value());
            return;
        }

        ClarificationMailContext context = mailContext(clarification);
        sendToEach(recipientIds, (recipient, coRecipientNames) -> new ClarificationCreatedMail(recipient, context, coRecipientNames));
    }

    void onClarificationDeleted(@Observes ClarificationDeletedEvent event) {
        MonthEndClarification clarification = event.clarification();
        Set<UserId> recipientIds = recipientPolicy.deletionRecipients(clarification);
        if (recipientIds.isEmpty()) {
            Log.debugf("No recipients for clarification-deleted notification of clarification %s", clarification.id().value());
            return;
        }

        ClarificationMailContext context = mailContext(clarification);
        sendToEach(recipientIds, (recipient, coRecipientNames) -> new ClarificationDeletedMail(recipient, context, coRecipientNames));
    }

    void onClarificationCompleted(@Observes ClarificationCompletedEvent event) {
        MonthEndClarification clarification = event.clarification();
        Optional<UserId> recipientId = recipientPolicy.resolutionRecipient(clarification);
        if (recipientId.isEmpty()) {
            Log.debugf("No recipient for clarification-completed notification of clarification %s", clarification.id().value());
            return;
        }

        User recipient = loadUser(recipientId.get());
        User resolver = loadUser(clarification.resolvedBy());
        notificationMailPort.send(new ClarificationCompletedMail(
                recipientOf(recipient), mailContext(clarification), resolver.name().displayName(), clarification.resolutionNote()));
    }

    void onZepMailProcessingFailed(@Observes ZepMailProcessingFailedEvent event) {
        if (event.creatorEmail() == null) {
            Log.info("Skipping ZEP processing failure notification because creator email is missing");
            return;
        }

        String recipientFirstName = resolveRecipientFirstName(event);

        notificationMailPort.send(new ZepClarificationProcessingErrorMail(
                new MailRecipient(event.creatorEmail(), recipientFirstName),
                normalizeOriginalRecipient(event.originalRecipient()),
                normalizeErrorMessage(event.errorMessage()),
                Objects.toString(event.rawMailContent(), "")
        ));
    }

    private ClarificationMailContext mailContext(MonthEndClarification clarification) {
        String creatorName = loadUser(clarification.createdBy()).name().displayName();
        String subjectEmployeeName = clarification.subjectEmployeeId() == null
                ? null
                : loadUser(clarification.subjectEmployeeId()).name().displayName();
        return new ClarificationMailContext(
                projectName(clarification.projectId()),
                clarification.month(), creatorName, subjectEmployeeName, clarification.text(),
                clarification.sourceSystem() == SourceSystem.ZEP);
    }

    private String projectName(ProjectId projectId) {
        return getProjectUseCase.execute(new GetProjectQuery(projectId))
                .map(Project::name)
                .orElseThrow(() -> new IllegalArgumentException("Unable to resolve project %s".formatted(projectId.value())));
    }

    private void sendToEach(Set<UserId> recipientIds, MailFactory mailFactory) {
        List<User> recipients = recipientIds.stream()
                .map(this::loadUser)
                .toList();
        for (User recipient : recipients) {
            List<String> coRecipientNames = recipients.stream()
                    .filter(other -> !other.id().equals(recipient.id()))
                    .map(other -> other.name().displayName())
                    .toList();
            notificationMailPort.send(mailFactory.create(recipientOf(recipient), coRecipientNames));
        }
    }

    private User loadUser(UserId userId) {
        return getUserUseCase.execute(new GetUserQuery(userId))
                .orElseThrow(() -> new IllegalArgumentException("Unable to resolve user %s".formatted(userId.value())));
    }

    private static MailRecipient recipientOf(User user) {
        return new MailRecipient(user.email(), user.name().firstname());
    }

    @FunctionalInterface
    private interface MailFactory {
        ClarificationMail create(MailRecipient recipient, List<String> coRecipientNames);
    }

    private String resolveRecipientFirstName(ZepMailProcessingFailedEvent event) {
        if (event.creatorUserId() == null) {
            return event.creatorEmail().value();
        }

        return getUserUseCase.execute(new GetUserQuery(event.creatorUserId()))
                .map(user -> user.name().firstname())
                .orElse(event.creatorEmail().value());
    }

    private String normalizeErrorMessage(String errorMessage) {
        return errorMessage == null || errorMessage.isBlank() ? "Unknown error" : errorMessage;
    }

    private String normalizeOriginalRecipient(String originalRecipient) {
        return originalRecipient == null || originalRecipient.isBlank() ? "unknown" : originalRecipient;
    }
}
