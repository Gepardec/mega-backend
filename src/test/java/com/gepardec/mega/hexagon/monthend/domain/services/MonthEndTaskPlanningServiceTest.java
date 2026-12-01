package com.gepardec.mega.hexagon.monthend.domain.services;

import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndProjectSnapshot;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.hexagon.shared.domain.model.FullName;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MonthEndTaskPlanningServiceTest {

    private final YearMonth month = YearMonth.of(2026, 3);

    private MonthEndTaskPlanningService service;

    @BeforeEach
    void setUp() {
        service = new MonthEndTaskPlanningService();
    }

    @Test
    void planEmployeeOwnedTasks_shouldCreateOnlyTimeCheck_whenProjectIsNonBillable() {
        UserRef employee = activeUser("employee");
        MonthEndProjectSnapshot project = activeProject(false, true, Set.of());

        List<MonthEndTask> tasks = service.planEmployeeOwnedTasks(month, project, employee);

        assertThat(tasks).singleElement()
                .satisfies(task -> {
                    assertThat(task.type()).isEqualTo(MonthEndTaskType.EMPLOYEE_TIME_CHECK);
                    assertThat(task.subjectEmployeeId()).isEqualTo(employee.id());
                    assertThat(task.eligibleActorIds()).containsExactly(employee.id());
                });
    }

    @Test
    void planEmployeeOwnedTasks_shouldCreateOnlyTimeCheck_whenProjectIsBillable() {
        UserRef employee = activeUser("employee");
        MonthEndProjectSnapshot project = activeProject(true, true, Set.of());

        List<MonthEndTask> tasks = service.planEmployeeOwnedTasks(month, project, employee);

        assertThat(tasks).singleElement()
                .satisfies(task -> {
                    assertThat(task.type()).isEqualTo(MonthEndTaskType.EMPLOYEE_TIME_CHECK);
                    assertThat(task.subjectEmployeeId()).isEqualTo(employee.id());
                    assertThat(task.eligibleActorIds()).containsExactly(employee.id());
                });
    }

    @Test
    void planProjectTasks_shouldIncludeLeadReviewAndAbrechnung_whenProjectIsBillableAndLeadsExist() {
        UserRef employeeA = activeUser("employee-a");
        UserRef employeeB = activeUser("employee-b");
        UserId leadA = UserId.of(Instancio.create(UUID.class));
        UserId leadB = UserId.of(Instancio.create(UUID.class));
        UserId coordinator = UserId.of(Instancio.create(UUID.class));
        MonthEndProjectSnapshot project = activeProject(true, true, Set.of(leadA, leadB));

        List<MonthEndTask> tasks = service.planProjectTasks(
                month,
                project,
                Set.of(leadA, leadB),
                Set.of(coordinator),
                new LinkedHashSet<>(Set.of(employeeA, employeeB)),
                true
        );

        assertThat(tasks).hasSize(7);
        assertThat(tasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW)
                .map(MonthEndTask::subjectEmployeeId)
                .toList())
                .containsExactlyInAnyOrder(employeeA.id(), employeeB.id());
        assertThat(tasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.LEISTUNGSNACHWEIS)
                .toList())
                .hasSize(2)
                .allSatisfy(task -> {
                    assertThat(task.subjectEmployeeId()).isIn(employeeA.id(), employeeB.id());
                    assertThat(task.eligibleActorIds()).containsExactly(coordinator);
                });
        assertThat(tasks.stream()
                .filter(task -> task.type() == MonthEndTaskType.ABRECHNUNG))
                .singleElement()
                .satisfies(task -> {
                    assertThat(task.subjectEmployeeId()).isNull();
                    assertThat(task.eligibleActorIds()).containsExactlyInAnyOrder(leadA, leadB);
                });
    }

    @Test
    void planProjectTasks_shouldSkipLeadOwnedTasks_whenNoActiveLeadsExist() {
        UserRef employee = activeUser("employee");
        MonthEndProjectSnapshot project = activeProject(true, true, Set.of());

        List<MonthEndTask> tasks = service.planProjectTasks(month, project, Set.of(), Set.of(UserId.of(Instancio.create(UUID.class))), Set.of(employee), true);

        assertThat(tasks).singleElement()
                .satisfies(task -> assertThat(task.type()).isEqualTo(MonthEndTaskType.EMPLOYEE_TIME_CHECK));
    }

    @Test
    void planProjectTasks_shouldNotCreateLeistungsnachweis_whenProjectIsNonBillable() {
        UserRef employee = activeUser("employee");
        UserId lead = UserId.of(Instancio.create(UUID.class));
        MonthEndProjectSnapshot project = activeProject(false, false, Set.of(lead));

        List<MonthEndTask> tasks = service.planProjectTasks(month, project, Set.of(lead), Set.of(UserId.of(Instancio.create(UUID.class))), Set.of(employee), true);

        assertThat(tasks).extracting(MonthEndTask::type)
                .containsExactlyInAnyOrder(
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        MonthEndTaskType.PROJECT_LEAD_REVIEW
                );
    }

    @Test
    void flagFalse_suppressesLeistungsnachweis() {
        UserRef employee = activeUser("employee");
        UserId lead = UserId.of(Instancio.create(UUID.class));
        MonthEndProjectSnapshot project = activeProject(true, false, Set.of(lead));

        List<MonthEndTask> tasks = service.planProjectTasks(month, project, Set.of(lead), Set.of(UserId.of(Instancio.create(UUID.class))), Set.of(employee), true);

        assertThat(tasks).extracting(MonthEndTask::type)
                .doesNotContain(MonthEndTaskType.LEISTUNGSNACHWEIS);
        assertThat(tasks).extracting(MonthEndTask::type)
                .contains(
                        MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        MonthEndTaskType.ABRECHNUNG
                );

    }


    @Test
    void flagTrue_containsLeistungsnachweis() {
        UserRef employee = activeUser("employee");
        UserId lead = UserId.of(Instancio.create(UUID.class));
        MonthEndProjectSnapshot project = activeProject(true, true, Set.of(lead));

        List<MonthEndTask> tasks = service.planProjectTasks(month, project, Set.of(lead), Set.of(UserId.of(Instancio.create(UUID.class))), Set.of(employee), true);

        assertThat(tasks).extracting(MonthEndTask::type)
                .contains(
                        MonthEndTaskType.LEISTUNGSNACHWEIS
                );

    }

    @Test
    void planProjectTasks_shouldSkipLeistungsnachweis_whenNoCoordinatorsExist() {
        UserRef employee = activeUser("employee");
        UserId lead = UserId.of(Instancio.create(UUID.class));
        MonthEndProjectSnapshot project = activeProject(true, true, Set.of(lead));

        List<MonthEndTask> tasks = service.planProjectTasks(month, project, Set.of(lead), Set.of(), Set.of(employee), true);

        assertThat(tasks).extracting(MonthEndTask::type)
                .containsExactlyInAnyOrder(
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        MonthEndTaskType.ABRECHNUNG
                );
        assertThat(tasks.stream().filter(task -> task.type() == MonthEndTaskType.PROJECT_LEAD_REVIEW))
                .allSatisfy(task -> assertThat(task.eligibleActorIds()).containsExactly(lead));
    }

    @Test
    void planProjectTasks_shouldMakeAllCoordinatorsEligibleAndNotLeads() {
        UserRef employee = activeUser("employee");
        UserId lead = UserId.of(Instancio.create(UUID.class));
        UserId coordinatorA = UserId.of(Instancio.create(UUID.class));
        UserId coordinatorB = UserId.of(Instancio.create(UUID.class));
        MonthEndProjectSnapshot project = activeProject(true, true, Set.of(lead));

        List<MonthEndTask> tasks = service.planProjectTasks(
                month, project, Set.of(lead), Set.of(coordinatorA, coordinatorB), Set.of(employee), true);

        assertThat(tasks.stream().filter(task -> task.type() == MonthEndTaskType.LEISTUNGSNACHWEIS))
                .singleElement()
                .satisfies(task -> assertThat(task.eligibleActorIds())
                        .containsExactlyInAnyOrder(coordinatorA, coordinatorB));
    }

    @Test
    void planProjectTasks_shouldCreateNoTasks_whenNobodyIsAssigned() {
        UserId lead = UserId.of(Instancio.create(UUID.class));
        MonthEndProjectSnapshot project = activeProject(true, true, Set.of(lead));

        List<MonthEndTask> tasks = service.planProjectTasks(
                month, project, Set.of(lead), Set.of(UserId.of(Instancio.create(UUID.class))), Set.of(), false);

        assertThat(tasks).isEmpty();
    }

    @Test
    void planProjectTasks_shouldCreateAbrechnung_whenOnlyTheLeadIsAssigned() {
        UserRef lead = activeUser("lead");
        MonthEndProjectSnapshot project = activeProject(true, false, Set.of(lead.id()));

        List<MonthEndTask> tasks = service.planProjectTasks(
                month, project, Set.of(lead.id()), Set.of(), Set.of(lead), true);

        assertThat(tasks.stream().filter(task -> task.type() == MonthEndTaskType.ABRECHNUNG))
                .singleElement()
                .satisfies(task -> assertThat(task.eligibleActorIds()).containsExactly(lead.id()));
    }

    @Test
    void planProjectTasks_shouldCreateOnlyAbrechnung_whenOnlyInactivePersonIsAssigned() {
        UserId lead = UserId.of(Instancio.create(UUID.class));
        MonthEndProjectSnapshot project = activeProject(true, true, Set.of(lead));

        List<MonthEndTask> tasks = service.planProjectTasks(
                month, project, Set.of(lead), Set.of(UserId.of(Instancio.create(UUID.class))), Set.of(), true);

        assertThat(tasks).singleElement()
                .satisfies(task -> {
                    assertThat(task.type()).isEqualTo(MonthEndTaskType.ABRECHNUNG);
                    assertThat(task.eligibleActorIds()).containsExactly(lead);
                });
    }

    private UserRef activeUser(String username) {
        return new UserRef(
                UserId.of(Instancio.create(UUID.class)),
                FullName.of(username, "User"),
                ZepUsername.of(username)
        );
    }

    private MonthEndProjectSnapshot activeProject(boolean billable, boolean leistungsnachweisEnabled, Set<UserId> leadIds) {
        return new MonthEndProjectSnapshot(
                ProjectId.of(Instancio.create(UUID.class)),
                91,
                "Project-91",
                billable,
                leistungsnachweisEnabled,
                leadIds
        );
    }
}
