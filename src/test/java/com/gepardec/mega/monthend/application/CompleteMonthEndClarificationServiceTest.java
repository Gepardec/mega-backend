package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.domain.event.ClarificationCompletedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationStatus;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;
import jakarta.enterprise.event.Event;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompleteMonthEndClarificationServiceTest {

    private final YearMonth month = YearMonth.of(2026, 3);
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
    private final UserId employeeId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadA = UserId.of(Instancio.create(UUID.class));
    private final UserId leadB = UserId.of(Instancio.create(UUID.class));
    private final Clock clock = Clock.fixed(Instant.parse("2026-03-31T10:00:00Z"), ZoneOffset.UTC);

    private MonthEndClarificationRepository clarificationRepository;
    private Event<ClarificationCompletedEvent> clarificationCompletedEvent;
    private CompleteMonthEndClarificationService service;

    @BeforeEach
    void setUp() {
        clarificationRepository = mock(MonthEndClarificationRepository.class);
        clarificationCompletedEvent = mock(Event.class);
        service = new CompleteMonthEndClarificationService(clarificationRepository, clock, clarificationCompletedEvent);
    }

    @Test
    void complete_shouldPersistResolvedClarification_whenLeadResolvesEmployeeCreatedClarification() {
        MonthEndClarification clarification = employeeCreatedClarification();
        when(clarificationRepository.findById(clarification.id())).thenReturn(Optional.of(clarification));

        MonthEndClarification result = service.execute(new CompleteMonthEndClarificationCommand(clarification.id(), leadA, "Handled"));

        assertThat(result.status()).isEqualTo(MonthEndClarificationStatus.DONE);
        assertThat(result.resolvedBy()).isEqualTo(leadA);
        assertThat(result.resolvedAt()).isEqualTo(clock.instant());
        assertThat(result.resolutionNote()).isEqualTo("Handled");
        verify(clarificationRepository).save(result);
        verify(clarificationCompletedEvent).fire(argThat(event ->
                event.clarification().id().equals(clarification.id())
                        && event.clarification().kind() == MonthEndClarificationKind.CLARIFICATION
                        && event.clarification().month().equals(month)
                        && event.clarification().projectId().equals(projectId)
                        && event.clarification().createdBy().equals(employeeId)
                        && event.clarification().eligibleProjectLeadIds().equals(Set.of(leadA, leadB))
                        && event.clarification().text().equals(clarification.text())
                        && event.clarification().resolvedBy().equals(leadA)
                        && "Handled".equals(event.clarification().resolutionNote())
        ));
    }

    @Test
    void complete_shouldPersistResolvedClarification_whenEmployeeResolvesLeadCreatedClarification() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                leadA, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "Please provide evidence.",
                Instant.parse("2026-03-31T08:00:00Z")
        );
        when(clarificationRepository.findById(clarification.id())).thenReturn(Optional.of(clarification));

        MonthEndClarification result = service.execute(new CompleteMonthEndClarificationCommand(clarification.id(), employeeId, "Evidence attached"));

        assertThat(result.status()).isEqualTo(MonthEndClarificationStatus.DONE);
        assertThat(result.resolvedBy()).isEqualTo(employeeId);
        verify(clarificationRepository).save(result);
    }

    @Test
    void complete_shouldPersistResolvedClarification_whenLeadBResolvesProjectLevelClarificationCreatedByLeadA() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                null,
                leadA, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "Cross-lead issue.",
                Instant.parse("2026-03-31T08:00:00Z")
        );
        when(clarificationRepository.findById(clarification.id())).thenReturn(Optional.of(clarification));

        MonthEndClarification result = service.execute(new CompleteMonthEndClarificationCommand(clarification.id(), leadB, "Acknowledged by lead B"));

        assertThat(result.status()).isEqualTo(MonthEndClarificationStatus.DONE);
        assertThat(result.resolvedBy()).isEqualTo(leadB);
        verify(clarificationRepository).save(result);
    }

    @Test
    void complete_shouldNotPersistAgain_whenClarificationAlreadyDone() {
        MonthEndClarification doneClarification = employeeCreatedClarification()
                .resolve(leadA, "Handled", Instant.parse("2026-03-31T09:00:00Z"));
        when(clarificationRepository.findById(doneClarification.id())).thenReturn(Optional.of(doneClarification));

        MonthEndClarification result = service.execute(new CompleteMonthEndClarificationCommand(doneClarification.id(), leadB, "Later handler"));

        assertThat(result.resolvedBy()).isEqualTo(leadA);
        verify(clarificationRepository, never()).save(doneClarification);
        verify(clarificationCompletedEvent, never()).fire(any());
    }

    @Test
    void complete_shouldThrow_whenClarificationIsMissing() {
        MonthEndClarificationId clarificationId = MonthEndClarificationId.generate();
        when(clarificationRepository.findById(clarificationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new CompleteMonthEndClarificationCommand(clarificationId, leadA, "Handled")))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.CLARIFICATION_NOT_FOUND))
                .hasMessageContaining("not found");
    }

    private MonthEndClarification employeeCreatedClarification() {
        return MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                employeeId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadA, leadB),
                "Please verify this.",
                Instant.parse("2026-03-31T08:00:00Z")
        );
    }
}
