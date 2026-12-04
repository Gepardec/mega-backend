package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.zep.rest.dto.ZepProject;
import com.gepardec.mega.zep.rest.dto.ZepProjectEmployee;
import com.gepardec.mega.zep.rest.dto.ZepProjectEmployeeType;
import com.gepardec.mega.zep.rest.service.ProjectService;
import io.smallrye.mutiny.Uni;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepProjectAdapterTest {

    @Mock
    ProjectService projectService;

    @Spy
    ZepProjectMapper mapper = Mappers.getMapper(ZepProjectMapper.class);

    @InjectMocks
    ZepProjectAdapter adapter;

    private ZepProjectEmployee employee(String username, int typeId) {
        return Instancio.of(ZepProjectEmployee.class)
                .set(field(ZepProjectEmployee::username), username)
                .set(field(ZepProjectEmployeeType::id), typeId)
                .create();
    }

    @Test
    void fetchAll_delegatesToProjectService() {
        ZepProject project = Instancio.of(ZepProject.class)
                .set(field(ZepProject::id), 1)
                .set(field(ZepProject::name), "Alpha")
                .create();
        when(projectService.getAllProjects()).thenReturn(List.of(project));

        var profiles = adapter.fetchAll();

        assertThat(profiles).hasSize(1);
        assertThat(profiles.getFirst().zepId()).isOne();
        assertThat(profiles.getFirst().name()).isEqualTo("Alpha");
    }

    @Test
    void fetchAll_mapsDateFieldsCorrectly() {
        ZepProject project = Instancio.of(ZepProject.class)
                .set(field(ZepProject::startDate), LocalDateTime.of(2024, 1, 1, 0, 0))
                .set(field(ZepProject::endDate), LocalDateTime.of(2024, 12, 31, 0, 0))
                .create();
        when(projectService.getAllProjects()).thenReturn(List.of(project));

        var profiles = adapter.fetchAll();

        assertThat(profiles.getFirst().startDate()).isEqualTo(LocalDateTime.of(2024, 1, 1, 0, 0).toLocalDate());
        assertThat(profiles.getFirst().endDate()).isEqualTo(LocalDateTime.of(2024, 12, 31, 0, 0).toLocalDate());
    }

    @Test
    void fetchAll_handlesNullDates() {
        ZepProject noEnd = Instancio.of(ZepProject.class)
                .set(field(ZepProject::endDate), null)
                .create();
        when(projectService.getAllProjects()).thenReturn(List.of(noEnd));

        var profiles = adapter.fetchAll();

        assertThat(profiles.getFirst().endDate()).isNull();
    }

    @Test
    void fetchLeadUsernames_filtersLeadsByTypeIdNonZero() {
        List<ZepProjectEmployee> employees = List.of(
                employee("lead1", 1),
                employee("regular", 0),
                employee("lead2", 2)
        );
        when(projectService.getProjectEmployeesForId(42, null)).thenReturn(employees);

        List<String> leads = adapter.fetchLeadUsernames(42);

        assertThat(leads)
                .containsExactlyInAnyOrder("lead1", "lead2")
                .doesNotContain("regular");
    }

    @Test
    void fetchLeadUsernames_excludesEmployeesWithNullType() {
        ZepProjectEmployee noType = Instancio.of(ZepProjectEmployee.class)
                .set(field(ZepProjectEmployee::username), "noteam")
                .set(field(ZepProjectEmployee::type), null)
                .create();
        when(projectService.getProjectEmployeesForId(10, null)).thenReturn(List.of(noType));

        List<String> leads = adapter.fetchLeadUsernames(10);

        assertThat(leads).isEmpty();
    }

    @Test
    void fetchLeadUsernames_returnsEmptyWhenNoLeads() {
        when(projectService.getProjectEmployeesForId(99, null)).thenReturn(List.of());

        List<String> leads = adapter.fetchLeadUsernames(99);

        assertThat(leads).isEmpty();
    }

    @Test
    void fetchMemberUsernames_returnsDistinctUsernames() {
        YearMonth month = YearMonth.of(2026, 3);
        when(projectService.getProjectEmployeesForId(11, month)).thenReturn(List.of(
                memberNamed("ada"), memberNamed("grace"), memberNamed("ada")
        ));

        assertThat(adapter.fetchMemberUsernames(11, month))
                .containsExactly(ZepUsername.of("ada"), ZepUsername.of("grace"));
    }

    @Test
    void fetchMemberUsernames_dropsNullAndBlankUsernames() {
        YearMonth month = YearMonth.of(2026, 3);
        when(projectService.getProjectEmployeesForId(11, month)).thenReturn(List.of(
                memberNamed("ada"), memberNamed(null), memberNamed(" ")
        ));

        assertThat(adapter.fetchMemberUsernames(11, month)).containsExactly(ZepUsername.of("ada"));
    }

    @Test
    void fetchMemberUsernamesAsync_returnsDistinctUsernames() {
        YearMonth month = YearMonth.of(2026, 3);
        when(projectService.getProjectEmployeesForIdAsync(11, month)).thenReturn(Uni.createFrom().item(List.of(
                memberNamed("ada"), memberNamed("grace"), memberNamed("ada")
        )));

        assertThat(adapter.fetchMemberUsernamesAsync(11, month).await().indefinitely())
                .containsExactly(ZepUsername.of("ada"), ZepUsername.of("grace"));
    }

    @Test
    void fetchMemberUsernamesAsync_dropsNullAndBlankUsernames() {
        YearMonth month = YearMonth.of(2026, 3);
        when(projectService.getProjectEmployeesForIdAsync(11, month)).thenReturn(Uni.createFrom().item(List.of(
                memberNamed("ada"), memberNamed(null), memberNamed(" ")
        )));

        assertThat(adapter.fetchMemberUsernamesAsync(11, month).await().indefinitely())
                .containsExactly(ZepUsername.of("ada"));
    }

    private static ZepProjectEmployee memberNamed(String username) {
        return Instancio.of(ZepProjectEmployee.class)
                .set(field(ZepProjectEmployee::username), username)
                .create();
    }
}
