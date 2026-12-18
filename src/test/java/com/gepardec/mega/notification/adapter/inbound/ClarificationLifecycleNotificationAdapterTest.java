package com.gepardec.mega.notification.adapter.inbound;

import com.gepardec.mega.monthend.domain.event.ClarificationCompletedEvent;
import com.gepardec.mega.monthend.domain.event.ClarificationCreatedEvent;
import com.gepardec.mega.monthend.domain.event.ClarificationDeletedEvent;
import com.gepardec.mega.monthend.domain.event.ClarificationUpdatedEvent;
import com.gepardec.mega.monthend.domain.event.ZepMailProcessingFailedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.notification.application.port.outbound.NotificationMailPort;
import com.gepardec.mega.notification.domain.mail.ClarificationCompletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationCreatedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationDeletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationMail;
import com.gepardec.mega.notification.domain.mail.ClarificationUpdatedMail;
import com.gepardec.mega.notification.domain.mail.MailRecipient;
import com.gepardec.mega.notification.domain.mail.NotificationMail;
import com.gepardec.mega.notification.domain.mail.ZepClarificationProcessingErrorMail;
import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.inbound.GetUserUseCase;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.User;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ClarificationLifecycleNotificationAdapterTest {

    private final MonthEndClarificationId clarificationId = MonthEndClarificationId.generate();
    private final UserId creatorId = UserId.of(Instancio.create(UUID.class));
    private final UserId subjectEmployeeId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadAId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadBId = UserId.of(Instancio.create(UUID.class));

    private NotificationMailPort notificationMailPort;
    private GetUserUseCase getUserUseCase;
    private ClarificationLifecycleNotificationAdapter adapter;

    @BeforeEach
    void setUp() {
        notificationMailPort = mock(NotificationMailPort.class);
        getUserUseCase = mock(GetUserUseCase.class);
        adapter = new ClarificationLifecycleNotificationAdapter(notificationMailPort, getUserUseCase);

        when(getUserUseCase.execute(creatorId)).thenReturn(Optional.of(user(creatorId, "Clara", "Creator")));
        when(getUserUseCase.execute(subjectEmployeeId)).thenReturn(Optional.of(user(subjectEmployeeId, "Elli", "Employee")));
        when(getUserUseCase.execute(leadAId)).thenReturn(Optional.of(user(leadAId, "Lara", "Lead")));
        when(getUserUseCase.execute(leadBId)).thenReturn(Optional.of(user(leadBId, "Luca", "Lead")));
    }

    @Test
    void onClarificationCreated_shouldSendClarificationCreatedMailForMegaClarification() {
        adapter.onClarificationCreated(new ClarificationCreatedEvent(
                clarificationId,
                SourceSystem.MEGA,
                creatorId,
                subjectEmployeeId,
                "Please review this.",
                Set.of(leadAId, leadBId)
        ));

        verify(notificationMailPort).send(new ClarificationCreatedMail(
                new MailRecipient(Email.of("elli.employee@example.com"), "Elli"),
                "Clara",
                "Please review this."
        ));
    }

    @Test
    void onClarificationCreated_shouldSuppressMailForZepClarification() {
        adapter.onClarificationCreated(new ClarificationCreatedEvent(
                clarificationId,
                SourceSystem.ZEP,
                creatorId,
                subjectEmployeeId,
                "Imported from ZEP.",
                Set.of(leadAId, leadBId)
        ));

        verifyNoInteractions(notificationMailPort);
    }

    @Test
    void onClarificationCompleted_shouldSendClarificationCompletedMailToCreator() {
        adapter.onClarificationCompleted(new ClarificationCompletedEvent(
                clarificationId,
                creatorId,
                subjectEmployeeId,
                "Please review this.",
                UserId.of(Instancio.create(UUID.class))
        ));

        verify(notificationMailPort).send(new ClarificationCompletedMail(
                new MailRecipient(Email.of("clara.creator@example.com"), "Clara"),
                "Elli",
                "Please review this."
        ));
    }

    @Test
    void onClarificationDeleted_shouldSendClarificationDeletedMailToSubjectEmployee() {
        adapter.onClarificationDeleted(new ClarificationDeletedEvent(
                clarificationId,
                creatorId,
                subjectEmployeeId,
                "Please review this.",
                Set.of(leadAId, leadBId)
        ));

        verify(notificationMailPort).send(new ClarificationDeletedMail(
                new MailRecipient(Email.of("elli.employee@example.com"), "Elli"),
                "Clara",
                "Please review this."
        ));
    }

    @Test
    void onClarificationUpdated_shouldSendClarificationUpdatedMailToSubjectEmployee() {
        adapter.onClarificationUpdated(new ClarificationUpdatedEvent(
                clarificationId,
                creatorId,
                subjectEmployeeId,
                "Edited text.",
                Set.of(leadAId, leadBId)
        ));

        verify(notificationMailPort).send(new ClarificationUpdatedMail(
                new MailRecipient(Email.of("elli.employee@example.com"), "Elli"),
                "Clara",
                "Edited text."
        ));
    }

    @Test
    void onClarificationUpdated_shouldSkipProjectLevelClarifications() {
        adapter.onClarificationUpdated(new ClarificationUpdatedEvent(
                clarificationId,
                creatorId,
                null,
                "Edited text.",
                Set.of(leadAId, leadBId)
        ));

        verifyNoInteractions(notificationMailPort);
    }

    @Test
    void onClarificationCreated_shouldFanOutToEligibleLeadsWhenSubjectEmployeeCreatesClarification() {
        adapter.onClarificationCreated(new ClarificationCreatedEvent(
                clarificationId,
                SourceSystem.MEGA,
                subjectEmployeeId,
                subjectEmployeeId,
                "Please review this.",
                Set.of(leadAId, leadBId)
        ));

        assertFanOutNotification(
                ClarificationCreatedMail.class,
                "Please review this."
        );
    }

    @Test
    void onClarificationUpdated_shouldFanOutToEligibleLeadsWhenSubjectEmployeeUpdatesClarification() {
        adapter.onClarificationUpdated(new ClarificationUpdatedEvent(
                clarificationId,
                subjectEmployeeId,
                subjectEmployeeId,
                "Edited text.",
                Set.of(leadAId, leadBId)
        ));

        assertFanOutNotification(
                ClarificationUpdatedMail.class,
                "Edited text."
        );
    }

    @Test
    void onClarificationDeleted_shouldFanOutToEligibleLeadsWhenSubjectEmployeeDeletesClarification() {
        adapter.onClarificationDeleted(new ClarificationDeletedEvent(
                clarificationId,
                subjectEmployeeId,
                subjectEmployeeId,
                "Deleted text.",
                Set.of(leadAId, leadBId)
        ));

        assertFanOutNotification(
                ClarificationDeletedMail.class,
                "Deleted text."
        );
    }

    @Test
    void onClarificationCompleted_shouldSkipWhenCreatorIsSystemActor() {
        adapter.onClarificationCompleted(new ClarificationCompletedEvent(
                clarificationId,
                SystemActor.USER_ID,
                subjectEmployeeId,
                "Completed by system.",
                creatorId
        ));

        verifyNoInteractions(notificationMailPort);
    }

    @Test
    void onZepMailProcessingFailed_shouldSendErrorMailWhenCreatorEmailIsPresent() {
        adapter.onZepMailProcessingFailed(new ZepMailProcessingFailedEvent(
                creatorId,
                Email.of("clara.creator@example.com"),
                "Max Mustermann",
                "boom",
                "Subject: ZEP\nBody: <table>...</table>"
        ));

        verify(notificationMailPort).send(new ZepClarificationProcessingErrorMail(
                new MailRecipient(Email.of("clara.creator@example.com"), "Clara"),
                "Max Mustermann",
                "boom",
                "Subject: ZEP\nBody: <table>...</table>"
        ));
    }

    @Test
    void onZepMailProcessingFailed_shouldSkipWhenCreatorEmailIsMissing() {
        adapter.onZepMailProcessingFailed(new ZepMailProcessingFailedEvent(
                creatorId,
                null,
                "Max Mustermann",
                "boom",
                "raw"
        ));

        verifyNoInteractions(notificationMailPort);
    }

    private User user(UserId userId, String firstname, String lastname) {
        String username = firstname.toLowerCase() + "." + lastname.toLowerCase();
        return new User(
                userId,
                Email.of(username + "@example.com"),
                FullName.of(firstname, lastname),
                ZepUsername.of(username),
                null,
                new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2024, 1, 1), null)),
                Set.of(Role.EMPLOYEE)
        );
    }

    private void assertFanOutNotification(Class<? extends ClarificationMail> mailType, String comment) {
        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(notificationMailPort, times(2)).send(captor.capture());

        assertThat(captor.getAllValues()).allSatisfy(mail -> {
            assertThat(mail).isInstanceOf(mailType);
            ClarificationMail clarificationMail = (ClarificationMail) mail;
            assertThat(clarificationMail.text()).isEqualTo(comment);
        });
        assertThat(captor.getAllValues())
                .extracting(NotificationMail::recipient)
                .containsExactlyInAnyOrder(
                        new MailRecipient(Email.of("lara.lead@example.com"), "Lara"),
                        new MailRecipient(Email.of("luca.lead@example.com"), "Luca")
                );
    }
}
