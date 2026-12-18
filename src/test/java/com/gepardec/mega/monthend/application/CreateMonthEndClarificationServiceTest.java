package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.domain.event.ClarificationCreatedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndEmployeeProjectContext;
import com.gepardec.mega.monthend.domain.model.MonthEndProjectContext;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import jakarta.enterprise.event.Event;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class CreateMonthEndClarificationServiceTest {

    private final YearMonth month = YearMonth.of(2026, 3);
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
    private final UserId employeeId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadA = UserId.of(Instancio.create(UUID.class));
    private final UserId leadB = UserId.of(Instancio.create(UUID.class));
    private final Clock clock = Clock.fixed(Instant.parse("2026-03-31T08:00:00Z"), ZoneOffset.UTC);

    private MonthEndClarificationRepository clarificationRepository;
    private MonthEndEmployeeProjectContextService employeeContextService;
    private MonthEndProjectContextService projectContextService;
    private Event<ClarificationCreatedEvent> clarificationCreatedEvent;
    private CreateMonthEndClarificationService service;

    @BeforeEach
    void setUp() {
        clarificationRepository = mock(MonthEndClarificationRepository.class);
        employeeContextService = mock(MonthEndEmployeeProjectContextService.class);
        projectContextService = mock(MonthEndProjectContextService.class);
        clarificationCreatedEvent = mock(Event.class);
        service = new CreateMonthEndClarificationService(
                clarificationRepository,
                employeeContextService,
                projectContextService,
                clock,
                clarificationCreatedEvent
        );
    }

    @Test
    void create_shouldPersistClarification_whenEmployeeCreatesInValidContext() {
        when(projectContextService.resolve(month, projectId))
                .thenReturn(projectContext(Set.of(leadA, leadB)));
        when(employeeContextService.resolve(any(MonthEndProjectContext.class), eq(employeeId)))
                .thenReturn(employeeContext(Set.of(leadA, leadB)));

        MonthEndClarification result = service.execute(
                new CreateMonthEndClarificationCommand(
                        month,
                        projectId,
                        employeeId,
                        employeeId,
                        "Please check this project entry.",
                        null
                )
        );

        assertThat(result.subjectEmployeeId()).isEqualTo(employeeId);
        assertThat(result.createdBy()).isEqualTo(employeeId);
        assertThat(result.sourceSystem()).isEqualTo(SourceSystem.MEGA);
        assertThat(result.eligibleProjectLeadIds()).containsExactlyInAnyOrder(leadA, leadB);
        assertThat(result.createdAt()).isEqualTo(clock.instant());
        verify(clarificationRepository).save(any(MonthEndClarification.class));
        verify(clarificationCreatedEvent).fire(argThat(event ->
                event.clarification().createdBy().equals(employeeId)
                        && event.clarification().subjectEmployeeId().equals(employeeId)
                        && event.clarification().sourceSystem() == SourceSystem.MEGA
                        && event.clarification().kind() == MonthEndClarificationKind.INFO
                        && event.clarification().month().equals(month)
                        && event.clarification().projectId().equals(projectId)
                        && "Please check this project entry.".equals(event.clarification().text())
                        && event.clarification().eligibleProjectLeadIds().equals(Set.of(leadA, leadB))
        ));
    }

    @Test
    void create_shouldPersistClarification_whenLeadCreatesForEmployee() {
        when(projectContextService.resolve(month, projectId))
                .thenReturn(projectContext(Set.of(leadA, leadB)));
        when(employeeContextService.resolve(any(MonthEndProjectContext.class), eq(employeeId)))
                .thenReturn(employeeContext(Set.of(leadA, leadB)));

        MonthEndClarification result = service.execute(
                new CreateMonthEndClarificationCommand(
                        month,
                        projectId,
                        employeeId,
                        leadA,
                        "Please update this from the lead perspective.",
                        null
                )
        );

        assertThat(result.subjectEmployeeId()).isEqualTo(employeeId);
        assertThat(result.createdBy()).isEqualTo(leadA);
        verify(clarificationRepository).save(any(MonthEndClarification.class));
    }

    @Test
    void create_shouldPersistProjectLevelClarification_whenLeadCreatesWithNoSubjectEmployee() {
        when(projectContextService.resolve(month, projectId))
                .thenReturn(projectContext(Set.of(leadA, leadB)));

        MonthEndClarification result = service.execute(
                new CreateMonthEndClarificationCommand(
                        month,
                        projectId,
                        null,
                        leadA,
                        "Cross-lead discussion.",
                        null
                )
        );

        assertThat(result.subjectEmployeeId()).isNull();
        assertThat(result.createdBy()).isEqualTo(leadA);
        assertThat(result.eligibleProjectLeadIds()).containsExactlyInAnyOrder(leadA, leadB);
        verify(clarificationRepository).save(any(MonthEndClarification.class));
        verify(clarificationCreatedEvent).fire(argThat(event ->
                event.clarification().createdBy().equals(leadA)
                        && event.clarification().kind() == MonthEndClarificationKind.CLARIFICATION
                        && event.clarification().subjectEmployeeId() == null
                        && event.clarification().eligibleProjectLeadIds().equals(Set.of(leadA, leadB))
        ));
    }

    @Test
    void create_shouldThrowNotAuthorized_whenNonLeadOmitsSubject() {
        when(projectContextService.resolve(month, projectId))
                .thenReturn(projectContext(Set.of(leadA, leadB)));

        assertThatThrownBy(() -> service.execute(new CreateMonthEndClarificationCommand(month, projectId, null, employeeId, "Need support.", null)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));

        verifyNoInteractions(clarificationRepository, clarificationCreatedEvent);
    }

    @Test
    void create_shouldThrowNotAuthorized_whenUserLeadsOnlyADifferentProjectAndOmitsSubject() {
        UserId otherProjectLead = UserId.of(Instancio.create(UUID.class));
        when(projectContextService.resolve(month, projectId))
                .thenReturn(projectContext(Set.of(leadA, leadB)));

        assertThatThrownBy(() -> service.execute(new CreateMonthEndClarificationCommand(month, projectId, null, otherProjectLead, "Need support.", null)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));

        verifyNoInteractions(clarificationRepository, clarificationCreatedEvent);
    }

    @Test
    void create_shouldUseLeadAsSubject_whenEligibleLeadNamesThemselves() {
        when(projectContextService.resolve(month, projectId))
                .thenReturn(projectContext(Set.of(leadA, leadB)));
        when(employeeContextService.resolve(any(MonthEndProjectContext.class), eq(leadA)))
                .thenReturn(employeeContext(Set.of(leadA, leadB)));

        MonthEndClarification result = service.execute(new CreateMonthEndClarificationCommand(month, projectId, leadA, leadA, "Own entries.", null));

        assertThat(result.subjectEmployeeId()).isEqualTo(leadA);
        assertThat(result.createdBy()).isEqualTo(leadA);
    }

    @Test
    void create_shouldThrowNotAuthorized_whenNonLeadNamesAnotherEmployee() {
        UserId otherEmployee = UserId.of(Instancio.create(UUID.class));
        when(projectContextService.resolve(month, projectId))
                .thenReturn(projectContext(Set.of(leadA, leadB)));

        assertThatThrownBy(() -> service.execute(new CreateMonthEndClarificationCommand(month, projectId, otherEmployee, employeeId, "Not allowed.", null)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));

        verifyNoInteractions(employeeContextService, clarificationRepository, clarificationCreatedEvent);
    }

    @Test
    void create_shouldThrowProjectContextNotFound_whenProjectIsUnknown() {
        when(projectContextService.resolve(month, projectId))
                .thenThrow(new DomainException(ErrorCode.PROJECT_NOT_ACTIVE, "month-end project context not found"));

        assertThatThrownBy(() -> service.execute(new CreateMonthEndClarificationCommand(month, projectId, employeeId, employeeId, "Please check this.", null)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.PROJECT_NOT_ACTIVE))
                .hasMessageContaining("context not found");

        verifyNoInteractions(employeeContextService, clarificationRepository, clarificationCreatedEvent);
    }

    @Test
    void create_shouldThrowNotAssigned_whenLeadNamesUnassignedEmployee() {
        when(projectContextService.resolve(month, projectId))
                .thenReturn(projectContext(Set.of(leadA, leadB)));
        when(employeeContextService.resolve(any(MonthEndProjectContext.class), eq(employeeId)))
                .thenThrow(new DomainException(ErrorCode.EMPLOYEE_NOT_ASSIGNED_TO_PROJECT, "not assigned"));

        assertThatThrownBy(() -> service.execute(new CreateMonthEndClarificationCommand(month, projectId, employeeId, leadA, "Not assigned.", null)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ASSIGNED_TO_PROJECT));

        verifyNoInteractions(clarificationRepository, clarificationCreatedEvent);
    }

    @Test
    void create_shouldLoadProjectContextOnceAndReuseItForSubject() {
        MonthEndProjectContext projectContext = projectContext(Set.of(leadA, leadB));
        when(projectContextService.resolve(month, projectId)).thenReturn(projectContext);
        when(employeeContextService.resolve(projectContext, employeeId))
                .thenReturn(employeeContext(Set.of(leadA, leadB)));

        service.execute(new CreateMonthEndClarificationCommand(month, projectId, employeeId, employeeId, "Please check this.", null));

        verify(projectContextService).resolve(month, projectId);
        verify(employeeContextService).resolve(projectContext, employeeId);
        verifyNoMoreInteractions(employeeContextService);
    }

    private MonthEndEmployeeProjectContext employeeContext(Set<UserId> eligibleLeadIds) {
        return new MonthEndEmployeeProjectContext(
                month,
                new Project(projectId, 77, "Project-77", LocalDate.of(2020, 1, 1), null, true, true, eligibleLeadIds),
                new UserRef(
                        employeeId,
                        FullName.of("Employee", "User"),
                        ZepUsername.of("employee")
                ),
                eligibleLeadIds
        );
    }

    private MonthEndProjectContext projectContext(Set<UserId> eligibleLeadIds) {
        return new MonthEndProjectContext(
                month,
                new Project(projectId, 77, "Project-77", LocalDate.of(2020, 1, 1), null, true, true, eligibleLeadIds),
                eligibleLeadIds
        );
    }
}
