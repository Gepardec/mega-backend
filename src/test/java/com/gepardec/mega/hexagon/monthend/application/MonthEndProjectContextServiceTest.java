package com.gepardec.mega.hexagon.monthend.application;

import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndProjectContext;
import com.gepardec.mega.hexagon.project.domain.model.Project;
import com.gepardec.mega.hexagon.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.hexagon.shared.domain.error.DomainException;
import com.gepardec.mega.hexagon.shared.domain.error.ErrorCode;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MonthEndProjectContextServiceTest {

    private final YearMonth month = YearMonth.of(2026, 3);
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
    private final UserId activeLeadId = UserId.of(Instancio.create(UUID.class));
    private final UserId inactiveLeadId = UserId.of(Instancio.create(UUID.class));

    private ProjectRepository projectRepository;
    private UserRepository userRepository;
    private MonthEndProjectContextService service;

    @BeforeEach
    void setUp() {
        projectRepository = mock(ProjectRepository.class);
        userRepository = mock(UserRepository.class);
        service = new MonthEndProjectContextService(projectRepository, userRepository);
    }

    @Test
    void resolve_shouldReturnContextWithOnlyActiveLeads_whenProjectExists() {
        Project project = project(LocalDate.of(2020, 1, 1), Set.of(activeLeadId, inactiveLeadId));
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByIds(Set.of(activeLeadId, inactiveLeadId)))
                .thenReturn(List.of(user(activeLeadId, null), user(inactiveLeadId, LocalDate.of(2026, 2, 28))));

        MonthEndProjectContext result = service.resolve(month, projectId);

        assertThat(result.month()).isEqualTo(month);
        assertThat(result.project()).isEqualTo(project);
        assertThat(result.eligibleProjectLeadIds()).containsExactly(activeLeadId);
    }

    @Test
    void resolve_shouldThrow_whenProjectIsUnknown() {
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resolve(month, projectId))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.PROJECT_NOT_ACTIVE))
                .hasMessageContaining("project context not found");
    }

    @Test
    void resolve_shouldThrow_whenProjectIsNotActiveInMonth() {
        when(projectRepository.findById(projectId))
                .thenReturn(Optional.of(project(LocalDate.of(2026, 4, 1), Set.of(activeLeadId))));

        assertThatThrownBy(() -> service.resolve(month, projectId))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.PROJECT_NOT_ACTIVE))
                .hasMessageContaining("project context not found");
    }

    private Project project(LocalDate startDate, Set<UserId> leads) {
        return new Project(projectId, 77, "Project-77", startDate, null, true, true, leads);
    }

    private static User user(UserId id, LocalDate employmentEnd) {
        return Instancio.of(User.class)
                .set(field(User::id), id)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), employmentEnd)))
                .create();
    }
}
