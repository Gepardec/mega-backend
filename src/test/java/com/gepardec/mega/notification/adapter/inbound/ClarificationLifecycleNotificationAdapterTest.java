package com.gepardec.mega.notification.adapter.inbound;

import com.gepardec.mega.monthend.domain.event.ClarificationCompletedEvent;
import com.gepardec.mega.monthend.domain.event.ClarificationCreatedEvent;
import com.gepardec.mega.monthend.domain.event.ClarificationDeletedEvent;
import com.gepardec.mega.monthend.domain.event.ZepMailProcessingFailedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationStatus;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.notification.application.port.outbound.NotificationMailPort;
import com.gepardec.mega.notification.domain.mail.ClarificationCompletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationCreatedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationDeletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationMailContext;
import com.gepardec.mega.notification.domain.mail.MailRecipient;
import com.gepardec.mega.notification.domain.mail.NotificationMail;
import com.gepardec.mega.notification.domain.mail.ZepClarificationProcessingErrorMail;
import com.gepardec.mega.notification.domain.service.ClarificationMailRecipientPolicy;
import com.gepardec.mega.project.application.port.inbound.GetProjectQuery;
import com.gepardec.mega.project.application.port.inbound.GetProjectUseCase;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.inbound.GetUserQuery;
import com.gepardec.mega.user.application.port.inbound.GetUserUseCase;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.User;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class ClarificationLifecycleNotificationAdapterTest {

    private static final MonthEndClarificationKind CLARIFICATION = MonthEndClarificationKind.CLARIFICATION;
    private static final Instant NOW = Instant.parse("2026-11-30T08:00:00Z");

    private final MonthEndClarificationId clarificationId = MonthEndClarificationId.generate();
    private final YearMonth month = YearMonth.of(2026, 11);
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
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
        GetProjectUseCase getProjectUseCase = mock(GetProjectUseCase.class);
        adapter = new ClarificationLifecycleNotificationAdapter(
                notificationMailPort, getUserUseCase, getProjectUseCase, new ClarificationMailRecipientPolicy());

        when(getUserUseCase.execute(new GetUserQuery(creatorId))).thenReturn(Optional.of(user(creatorId, "Clara", "Creator")));
        when(getUserUseCase.execute(new GetUserQuery(subjectEmployeeId))).thenReturn(Optional.of(user(subjectEmployeeId, "Elli", "Employee")));
        when(getUserUseCase.execute(new GetUserQuery(leadAId))).thenReturn(Optional.of(user(leadAId, "Lara", "Lead")));
        when(getUserUseCase.execute(new GetUserQuery(leadBId))).thenReturn(Optional.of(user(leadBId, "Luca", "Lead")));
        when(getProjectUseCase.execute(new GetProjectQuery(projectId))).thenReturn(Optional.of(Instancio.of(Project.class)
                .set(field(Project::id), projectId)
                .set(field(Project::name), "Alpha")
                .set(field(Project::leistungsnachweisEnabled), false)
                .create()));
    }

    @Test
    void onClarificationCreated_shouldNotifyEveryLeadWithCoRecipientNames_whenSubjectEmployeeCreatesClarification() {
        adapter.onClarificationCreated(created(SourceSystem.MEGA, CLARIFICATION, subjectEmployeeId, subjectEmployeeId));

        ClarificationMailContext context = new ClarificationMailContext(
                "Alpha", month, "Elli Employee", "Elli Employee", "Please review this.", false);
        verify(notificationMailPort).send(new ClarificationCreatedMail(
                new MailRecipient(Email.of("lara.lead@example.com"), "Lara"), context, List.of("Luca Lead")));
        verify(notificationMailPort).send(new ClarificationCreatedMail(
                new MailRecipient(Email.of("luca.lead@example.com"), "Luca"), context, List.of("Lara Lead")));
    }

    @Test
    void onClarificationCreated_shouldNotifySubjectEmployeeOnly_whenLeadCreatesForEmployee() {
        adapter.onClarificationCreated(created(SourceSystem.MEGA, CLARIFICATION, leadAId, subjectEmployeeId));

        verify(notificationMailPort).send(new ClarificationCreatedMail(
                new MailRecipient(Email.of("elli.employee@example.com"), "Elli"),
                new ClarificationMailContext("Alpha", month, "Lara Lead", "Elli Employee", "Please review this.", false),
                List.of()));
        verify(notificationMailPort).send(any());
    }

    @Test
    void onClarificationCreated_shouldNotifyOtherLeads_whenLeadCreatesProjectLevelClarification() {
        adapter.onClarificationCreated(created(SourceSystem.MEGA, CLARIFICATION, leadAId, null));

        verify(notificationMailPort).send(new ClarificationCreatedMail(
                new MailRecipient(Email.of("luca.lead@example.com"), "Luca"),
                new ClarificationMailContext("Alpha", month, "Lara Lead", null, "Please review this.", false),
                List.of()));
        verify(notificationMailPort).send(any());
    }

    @Test
    void onClarificationCreated_shouldSendNothing_whenKindIsInfo() {
        adapter.onClarificationCreated(created(SourceSystem.MEGA, MonthEndClarificationKind.INFO, subjectEmployeeId, subjectEmployeeId));

        verifyNoInteractions(notificationMailPort);
    }

    @Test
    void onClarificationCreated_shouldSendNothing_whenClarificationComesFromZep() {
        adapter.onClarificationCreated(created(SourceSystem.ZEP, CLARIFICATION, leadAId, subjectEmployeeId));

        verifyNoInteractions(notificationMailPort);
    }

    @Test
    void onClarificationCreated_shouldSendNothing_whenOnlyLeadCreatesProjectLevelClarification() {
        adapter.onClarificationCreated(new ClarificationCreatedEvent(new MonthEndClarification(
                clarificationId, month, projectId, null, leadAId, SourceSystem.MEGA, CLARIFICATION, Set.of(leadAId),
                MonthEndClarificationStatus.OPEN, "Alone.", null, null, NOW, null, NOW)));

        verifyNoInteractions(notificationMailPort);
    }

    @Test
    void onClarificationDeleted_shouldNotifyEveryLead_whenSubjectEmployeeDeletesClarification() {
        adapter.onClarificationDeleted(deleted(SourceSystem.MEGA, CLARIFICATION, subjectEmployeeId, subjectEmployeeId));

        ArgumentCaptor<NotificationMail> captor = ArgumentCaptor.forClass(NotificationMail.class);
        verify(notificationMailPort, times(2)).send(captor.capture());
        assertThat(captor.getAllValues()).allSatisfy(mail -> assertThat(mail).isInstanceOf(ClarificationDeletedMail.class));
        assertThat(captor.getAllValues()).extracting(mail -> mail.recipient().email())
                .containsExactlyInAnyOrder(Email.of("lara.lead@example.com"), Email.of("luca.lead@example.com"));
    }

    @Test
    void onClarificationDeleted_shouldNotifySubjectEmployee_whenZepClarificationIsDeleted() {
        adapter.onClarificationDeleted(deleted(SourceSystem.ZEP, CLARIFICATION, leadAId, subjectEmployeeId));

        verify(notificationMailPort).send(new ClarificationDeletedMail(
                new MailRecipient(Email.of("elli.employee@example.com"), "Elli"),
                new ClarificationMailContext("Alpha", month, "Lara Lead", "Elli Employee", "Please review this.", true),
                List.of()));
    }

    @Test
    void onClarificationDeleted_shouldSendNothing_whenKindIsInfo() {
        adapter.onClarificationDeleted(deleted(SourceSystem.MEGA, MonthEndClarificationKind.INFO, subjectEmployeeId, subjectEmployeeId));

        verifyNoInteractions(notificationMailPort);
    }

    @Test
    void onClarificationCompleted_shouldNotifyCreatorWithResolverAndNote() {
        adapter.onClarificationCompleted(completed(CLARIFICATION, creatorId, leadAId, "Booked on project Beta"));

        verify(notificationMailPort).send(new ClarificationCompletedMail(
                new MailRecipient(Email.of("clara.creator@example.com"), "Clara"),
                new ClarificationMailContext("Alpha", month, "Clara Creator", "Elli Employee", "Please review this.", false),
                "Lara Lead",
                "Booked on project Beta"));
    }

    @Test
    void onClarificationCompleted_shouldSendNothing_whenCreatorResolvesOwnClarification() {
        adapter.onClarificationCompleted(completed(CLARIFICATION, creatorId, creatorId, null));

        verifyNoInteractions(notificationMailPort);
    }

    @Test
    void onClarificationCompleted_shouldSendNothing_whenCreatorIsSystemActor() {
        adapter.onClarificationCompleted(completed(CLARIFICATION, SystemActor.USER_ID, subjectEmployeeId, null));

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

    private ClarificationCreatedEvent created(SourceSystem sourceSystem, MonthEndClarificationKind kind, UserId creator, UserId subject) {
        return new ClarificationCreatedEvent(clarification(sourceSystem, kind, creator, subject));
    }

    private ClarificationDeletedEvent deleted(SourceSystem sourceSystem, MonthEndClarificationKind kind, UserId creator, UserId subject) {
        return new ClarificationDeletedEvent(clarification(sourceSystem, kind, creator, subject));
    }

    private ClarificationCompletedEvent completed(MonthEndClarificationKind kind, UserId creator, UserId resolver, String note) {
        return new ClarificationCompletedEvent(new MonthEndClarification(
                clarificationId, month, projectId, subjectEmployeeId, creator, SourceSystem.MEGA, kind,
                Set.of(leadAId, leadBId), MonthEndClarificationStatus.DONE, "Please review this.", note, resolver, NOW, NOW, NOW));
    }

    private MonthEndClarification clarification(SourceSystem sourceSystem, MonthEndClarificationKind kind, UserId creator, UserId subject) {
        return new MonthEndClarification(
                clarificationId, month, projectId, subject, creator, sourceSystem, kind, Set.of(leadAId, leadBId),
                kind == MonthEndClarificationKind.INFO ? null : MonthEndClarificationStatus.OPEN,
                "Please review this.", null, null, NOW, null, NOW);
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
}
