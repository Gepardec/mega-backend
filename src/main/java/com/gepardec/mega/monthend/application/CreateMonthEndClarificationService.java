package com.gepardec.mega.monthend.application;

import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.domain.event.ClarificationCreatedEvent;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndProjectContext;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.monthend.domain.port.outbound.MonthEndClarificationRepository;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Event;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;

@ApplicationScoped
@Transactional
public class CreateMonthEndClarificationService implements CreateMonthEndClarificationUseCase {

    private final MonthEndClarificationRepository monthEndClarificationRepository;
    private final MonthEndEmployeeProjectContextService employeeContextService;
    private final MonthEndProjectContextService projectContextService;
    private final Clock clock;
    private final Event<ClarificationCreatedEvent> clarificationCreatedEvent;

    @Inject
    public CreateMonthEndClarificationService(
            MonthEndClarificationRepository monthEndClarificationRepository,
            MonthEndEmployeeProjectContextService employeeContextService,
            MonthEndProjectContextService projectContextService,
            Clock clock,
            Event<ClarificationCreatedEvent> clarificationCreatedEvent
    ) {
        this.monthEndClarificationRepository = monthEndClarificationRepository;
        this.employeeContextService = employeeContextService;
        this.projectContextService = projectContextService;
        this.clock = clock;
        this.clarificationCreatedEvent = clarificationCreatedEvent;
    }

    @Override
    public MonthEndClarification execute(CreateMonthEndClarificationCommand command) {

        MonthEndProjectContext projectContext = projectContextService.resolve(command.month(), command.projectId());

        // The factory enforces who may create; it runs before the subject checks so a caller who
        // is not allowed gets 403 even when the named employee is not assigned.
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                command.month(),
                command.projectId(),
                command.subjectEmployeeId(),
                command.actorId(),
                SourceSystem.MEGA,
                command.kind(),
                projectContext.eligibleProjectLeadIds(),
                command.text(),
                clock.instant()
        );
        if (command.subjectEmployeeId() != null) {
            employeeContextService.resolve(projectContext, command.subjectEmployeeId());
        }
        monthEndClarificationRepository.save(clarification);
        clarificationCreatedEvent.fire(new ClarificationCreatedEvent(clarification));

        Log.infof(
                "Created month-end clarification %s for project %s, employee %s, month %s",
                clarification.id().value(),
                command.projectId().value(),
                command.subjectEmployeeId() != null ? command.subjectEmployeeId().value() : "project-level",
                command.month()
        );
        return clarification;
    }
}
