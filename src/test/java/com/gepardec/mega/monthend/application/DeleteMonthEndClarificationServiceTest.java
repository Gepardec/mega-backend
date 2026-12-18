package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.DeleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.domain.event.ClarificationDeletedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;
import jakarta.enterprise.event.Event;
import org.assertj.core.api.ThrowableAssert;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeleteMonthEndClarificationServiceTest {

    private final YearMonth month = YearMonth.of(2026, 3);
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
    private final UserId creatorId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadId = UserId.of(Instancio.create(UUID.class));
    private final Instant createdAt = Instant.parse("2026-03-31T08:00:00Z");

    private MonthEndClarificationRepository clarificationRepository;
    private Event<ClarificationDeletedEvent> clarificationDeletedEvent;
    private DeleteMonthEndClarificationService service;

    @BeforeEach
    void setUp() {
        clarificationRepository = mock(MonthEndClarificationRepository.class);
        clarificationDeletedEvent = mock(Event.class);
        service = new DeleteMonthEndClarificationService(clarificationRepository, clarificationDeletedEvent);
    }

    @Test
    void delete_shouldDeleteClarification_whenActorIsCreatorAndClarificationIsOpen() {
        MonthEndClarification clarification = openEmployeeClarification();
        when(clarificationRepository.findById(clarification.id())).thenReturn(Optional.of(clarification));

        service.execute(new DeleteMonthEndClarificationCommand(clarification.id(), creatorId));

        verify(clarificationRepository).delete(clarification.id());
        verify(clarificationDeletedEvent).fire(argThat(event ->
                event.clarification().id().equals(clarification.id())
                        && event.clarification().kind() == MonthEndClarificationKind.CLARIFICATION
                        && event.clarification().sourceSystem() == SourceSystem.MEGA
                        && event.clarification().createdBy().equals(creatorId)
                        && event.clarification().subjectEmployeeId().equals(creatorId)
                        && event.clarification().month().equals(month)
                        && event.clarification().projectId().equals(projectId)
                        && event.clarification().text().equals(clarification.text())
                        && event.clarification().eligibleProjectLeadIds().equals(Set.of(leadId))
        ));
    }

    @Test
    void delete_shouldDeleteInfoNote_whenActorIsCreator() {
        MonthEndClarification note = infoNote();
        when(clarificationRepository.findById(note.id())).thenReturn(Optional.of(note));

        service.execute(new DeleteMonthEndClarificationCommand(note.id(), creatorId));

        verify(clarificationRepository).delete(note.id());
        verify(clarificationDeletedEvent).fire(argThat(event -> event.clarification().kind() == MonthEndClarificationKind.INFO));
    }

    @Test
    void delete_shouldThrow_whenActorIsNotCreator() {
        MonthEndClarification clarification = openEmployeeClarification();
        when(clarificationRepository.findById(clarification.id())).thenReturn(Optional.of(clarification));

        ThrowableAssert.ThrowingCallable throwingCallable = () -> service.execute(new DeleteMonthEndClarificationCommand(clarification.id(), leadId));

        assertThatThrownBy(throwingCallable)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN))
                .hasMessageContaining("not allowed");

        verify(clarificationRepository, never()).delete(clarification.id());
    }

    @Test
    void delete_shouldThrow_whenClarificationIsDone() {
        MonthEndClarification done = openEmployeeClarification()
                .resolve(leadId, "Resolved", createdAt.plusSeconds(60));
        when(clarificationRepository.findById(done.id())).thenReturn(Optional.of(done));

        ThrowableAssert.ThrowingCallable throwingCallable = () -> service.execute(new DeleteMonthEndClarificationCommand(done.id(), creatorId));

        assertThatThrownBy(throwingCallable)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.CLARIFICATION_CLOSED))
                .hasMessageContaining("cannot be deleted");

        verify(clarificationRepository, never()).delete(done.id());
    }

    @Test
    void delete_shouldThrow_whenClarificationIsNotFound() {
        MonthEndClarificationId id = MonthEndClarificationId.generate();
        when(clarificationRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new DeleteMonthEndClarificationCommand(id, creatorId)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.CLARIFICATION_NOT_FOUND))
                .hasMessageContaining("not found");
    }

    private MonthEndClarification openEmployeeClarification() {
        return MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                creatorId,
                creatorId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadId),
                "Please verify this.",
                createdAt
        );
    }

    private MonthEndClarification infoNote() {
        return MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                creatorId,
                creatorId, SourceSystem.MEGA, null,
                Set.of(leadId),
                "Waiting for feedback.",
                createdAt
        );
    }
}
