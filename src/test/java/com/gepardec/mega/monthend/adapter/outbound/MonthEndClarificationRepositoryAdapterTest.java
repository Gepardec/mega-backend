package com.gepardec.mega.monthend.adapter.outbound;

import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationStatus;
import com.gepardec.mega.monthend.domain.model.MonthEndScope;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.project.adapter.outbound.ProjectRepositoryAdapter;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.model.ZepProjectProfile;
import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.adapter.outbound.UserRepositoryAdapter;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.User;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestTransaction
class MonthEndClarificationRepositoryAdapterTest {

    @Inject
    MonthEndClarificationRepositoryAdapter clarificationRepositoryAdapter;

    @Inject
    UserRepositoryAdapter userRepositoryAdapter;

    @Inject
    ProjectRepositoryAdapter projectRepositoryAdapter;

    @Test
    void findClarifications_subjectEmployeeScope_shouldReturnOpenAndDoneClarificationsForSubjectEmployee() {
        YearMonth month = YearMonth.of(2026, 3);
        User employee = user("employee-all", Set.of(Role.EMPLOYEE));
        User lead = user("lead-all", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User otherEmployee = user("other-employee-all", Set.of(Role.EMPLOYEE));
        userRepositoryAdapter.saveAll(List.of(employee, lead, otherEmployee));

        Project project = project(52, true);
        projectRepositoryAdapter.saveAll(List.of(project));

        MonthEndClarification openClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                project.id(),
                employee.id(),
                employee.id(), SourceSystem.MEGA, null,
                Set.of(lead.id()),
                "Please review this open clarification.",
                Instant.parse("2026-03-31T09:00:00Z")
        );
        MonthEndClarification doneClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                project.id(),
                employee.id(),
                employee.id(),
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(lead.id()),
                "Already resolved clarification",
                Instant.parse("2026-03-31T09:05:00Z")
        ).resolve(lead.id(), "Handled", Instant.parse("2026-03-31T09:10:00Z"));
        MonthEndClarification otherMonthClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month.plusMonths(1),
                project.id(),
                employee.id(),
                employee.id(), SourceSystem.MEGA, null,
                Set.of(lead.id()),
                "Other month clarification",
                Instant.parse("2026-04-01T09:00:00Z")
        );
        MonthEndClarification otherEmployeeClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                project.id(),
                otherEmployee.id(),
                otherEmployee.id(), SourceSystem.MEGA, null,
                Set.of(lead.id()),
                "Other employee clarification",
                Instant.parse("2026-03-31T09:15:00Z")
        );
        clarificationRepositoryAdapter.save(openClarification);
        clarificationRepositoryAdapter.save(doneClarification);
        clarificationRepositoryAdapter.save(otherMonthClarification);
        clarificationRepositoryAdapter.save(otherEmployeeClarification);

        List<MonthEndClarification> clarifications = clarificationRepositoryAdapter.findClarifications(
                month,
                new MonthEndScope.SubjectEmployee(employee.id())
        );

        assertThat(clarifications).containsExactlyInAnyOrder(openClarification, doneClarification);
    }

    @Test
    void findClarifications_ledProjectsScope_shouldIncludeProjectLevelClarifications() {
        YearMonth month = YearMonth.of(2026, 3);
        User leadA = user("pl-leadA", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadB = user("pl-leadB", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadC = user("pl-leadC", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        userRepositoryAdapter.saveAll(List.of(leadA, leadB, leadC));

        Project project = project(199, true);
        projectRepositoryAdapter.saveAll(List.of(project));

        MonthEndClarification projectLevelClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                project.id(),
                null,
                leadA.id(), SourceSystem.MEGA, null,
                Set.of(leadA.id(), leadB.id()),
                "Cross-lead discussion.",
                Instant.parse("2026-03-31T08:00:00Z")
        );
        clarificationRepositoryAdapter.save(projectLevelClarification);

        assertThat(clarificationRepositoryAdapter.findClarifications(month, new MonthEndScope.LedProjects(leadA.id())))
                .containsExactly(projectLevelClarification);
        assertThat(clarificationRepositoryAdapter.findClarifications(month, new MonthEndScope.LedProjects(leadB.id())))
                .containsExactly(projectLevelClarification);
        assertThat(clarificationRepositoryAdapter.findClarifications(month, new MonthEndScope.LedProjects(leadC.id())))
                .isEmpty();
    }

    @Test
    void save_shouldRoundTripInfoNoteWithoutStatusAndClarificationWithKind() {
        YearMonth month = YearMonth.of(2026, 3);
        User employee = user("kind-employee", Set.of(Role.EMPLOYEE));
        User lead = user("kind-lead", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        userRepositoryAdapter.saveAll(List.of(employee, lead));

        Project project = project(300, true);
        projectRepositoryAdapter.saveAll(List.of(project));

        MonthEndClarification info = MonthEndClarification.create(
                MonthEndClarificationId.generate(), month, project.id(), employee.id(), employee.id(), SourceSystem.MEGA, null,
                Set.of(lead.id()), "Waiting for feedback.", Instant.parse("2026-03-31T09:00:00Z"));
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(), month, project.id(), employee.id(), lead.id(), SourceSystem.MEGA, null,
                Set.of(lead.id()), "Please check.", Instant.parse("2026-03-31T09:05:00Z"));
        clarificationRepositoryAdapter.save(info);
        clarificationRepositoryAdapter.save(clarification);

        assertThat(clarificationRepositoryAdapter.findById(info.id())).hasValueSatisfying(stored -> {
            assertThat(stored.kind()).isEqualTo(MonthEndClarificationKind.INFO);
            assertThat(stored.status()).isNull();
        });
        assertThat(clarificationRepositoryAdapter.findById(clarification.id())).hasValueSatisfying(stored -> {
            assertThat(stored.kind()).isEqualTo(MonthEndClarificationKind.CLARIFICATION);
            assertThat(stored.status()).isEqualTo(MonthEndClarificationStatus.OPEN);
        });
    }

    @Test
    void delete_shouldRemoveClarificationFromRepository() {
        YearMonth month = YearMonth.of(2026, 3);
        User employee = user("del-employee", Set.of(Role.EMPLOYEE));
        User lead = user("del-lead", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        userRepositoryAdapter.saveAll(List.of(employee, lead));

        Project project = project(299, true);
        projectRepositoryAdapter.saveAll(List.of(project));

        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                project.id(),
                employee.id(),
                employee.id(), SourceSystem.MEGA, null,
                Set.of(lead.id()),
                "To be deleted.",
                Instant.parse("2026-03-31T08:00:00Z")
        );
        clarificationRepositoryAdapter.save(clarification);
        assertThat(clarificationRepositoryAdapter.findById(clarification.id())).isPresent();

        clarificationRepositoryAdapter.delete(clarification.id());

        assertThat(clarificationRepositoryAdapter.findById(clarification.id())).isEmpty();
    }

    @Test
    void findClarifications_ledProjectsScope_shouldReturnOpenAndDoneClarificationsForLedProjects() {
        YearMonth month = YearMonth.of(2026, 3);
        User employee = user("subject-all", Set.of(Role.EMPLOYEE));
        User leadA = user("lead-all-a", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadB = user("lead-all-b", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        User leadC = user("lead-all-c", Set.of(Role.EMPLOYEE, Role.PROJECT_LEAD));
        userRepositoryAdapter.saveAll(List.of(employee, leadA, leadB, leadC));

        Project visibleProject = project(109, true);
        Project hiddenProject = project(110, true);
        projectRepositoryAdapter.saveAll(List.of(visibleProject, hiddenProject));

        MonthEndClarification openClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                visibleProject.id(),
                employee.id(),
                leadA.id(), SourceSystem.MEGA, null,
                Set.of(leadA.id(), leadB.id()),
                "Open clarification for led project",
                Instant.parse("2026-03-31T10:00:00Z")
        );
        MonthEndClarification doneClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                visibleProject.id(),
                employee.id(),
                employee.id(),
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadA.id(), leadB.id()),
                "Done clarification for led project",
                Instant.parse("2026-03-31T10:05:00Z")
        ).resolve(leadA.id(), "Resolved", Instant.parse("2026-03-31T10:06:00Z"));
        MonthEndClarification otherMonthClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month.plusMonths(1),
                visibleProject.id(),
                employee.id(),
                employee.id(), SourceSystem.MEGA, null,
                Set.of(leadA.id(), leadB.id()),
                "Other month clarification",
                Instant.parse("2026-04-01T10:00:00Z")
        );
        MonthEndClarification outOfScopeClarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                hiddenProject.id(),
                employee.id(),
                leadC.id(), SourceSystem.MEGA, null,
                Set.of(leadC.id()),
                "Hidden clarification",
                Instant.parse("2026-03-31T10:07:00Z")
        );
        clarificationRepositoryAdapter.save(openClarification);
        clarificationRepositoryAdapter.save(doneClarification);
        clarificationRepositoryAdapter.save(otherMonthClarification);
        clarificationRepositoryAdapter.save(outOfScopeClarification);

        assertThat(clarificationRepositoryAdapter.findClarifications(month, new MonthEndScope.LedProjects(leadA.id())))
                .containsExactlyInAnyOrder(openClarification, doneClarification);
        assertThat(clarificationRepositoryAdapter.findClarifications(month, new MonthEndScope.LedProjects(leadB.id())))
                .containsExactlyInAnyOrder(openClarification, doneClarification);
        assertThat(clarificationRepositoryAdapter.findClarifications(month, new MonthEndScope.LedProjects(leadC.id())))
                .containsExactly(outOfScopeClarification);
    }

    private User user(String username, Set<Role> roles) {
        return new User(
                UserId.generate(),
                Email.of(username + "@example.com"),
                FullName.of("Test", "User"),
                ZepUsername.of(username),
                null,
                new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)),
                roles
        );
    }

    private Project project(int zepId, boolean billable) {
        return Project.create(
                ProjectId.generate(),
                new ZepProjectProfile(zepId, "Project-" + zepId, LocalDate.of(2025, 1, 1), null, billable)
        );
    }
}
