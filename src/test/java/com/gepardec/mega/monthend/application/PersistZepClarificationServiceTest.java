package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.domain.event.ClarificationCreatedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndEmployeeProjectContext;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import com.gepardec.mega.project.domain.model.Project;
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

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class PersistZepClarificationServiceTest {

    private final YearMonth month = YearMonth.of(2023, 11);
    private final UserId creatorId = UserId.of(Instancio.create(UUID.class));
    private final UserId subjectEmployeeId = UserId.of(Instancio.create(UUID.class));
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
    private final Clock clock = Clock.fixed(Instant.parse("2023-11-03T10:15:30Z"), ZoneOffset.UTC);

    private MonthEndClarificationRepository monthEndClarificationRepository;
    private Event<ClarificationCreatedEvent> clarificationCreatedEvent;
    private PersistZepClarificationService service;

    @BeforeEach
    void setUp() {
        monthEndClarificationRepository = mock(MonthEndClarificationRepository.class);
        clarificationCreatedEvent = mock(Event.class);
        service = new PersistZepClarificationService(
                monthEndClarificationRepository,
                clock,
                clarificationCreatedEvent
        );
    }

    @Test
    void persist_shouldSaveClarificationAndFireCreatedEvent() {
        service.persist(
                month,
                employeeContext(),
                creatorId,
                "<table>...</table>"
        );

        verify(monthEndClarificationRepository).save(argThat(clarification ->
                clarification.sourceSystem() == SourceSystem.ZEP
                        && clarification.kind() == MonthEndClarificationKind.CLARIFICATION
                        && clarification.projectId().equals(projectId)
                        && clarification.subjectEmployeeId().equals(subjectEmployeeId)
                        && clarification.createdBy().equals(creatorId)
                        && "<table>...</table>".equals(clarification.text())
                        && clarification.createdAt().equals(clock.instant())
        ));
        verify(clarificationCreatedEvent).fire(argThat(event ->
                event.clarification().sourceSystem() == SourceSystem.ZEP
                        && event.clarification().kind() == MonthEndClarificationKind.CLARIFICATION
                        && event.clarification().month().equals(month)
                        && event.clarification().projectId().equals(projectId)
                        && event.clarification().eligibleProjectLeadIds().equals(Set.of(creatorId))
                        && event.clarification().createdBy().equals(creatorId)
                        && event.clarification().subjectEmployeeId().equals(subjectEmployeeId)
                        && "<table>...</table>".equals(event.clarification().text())
        ));
    }

    private MonthEndEmployeeProjectContext employeeContext() {
        return new MonthEndEmployeeProjectContext(
                month,
                new Project(projectId, 77, "Gepardec", LocalDate.of(2020, 1, 1), null, true, true, Set.of(creatorId)),
                new UserRef(subjectEmployeeId, FullName.of("Max", "Mustermann"), ZepUsername.of("max.mustermann")),
                Set.of(creatorId)
        );
    }
}
