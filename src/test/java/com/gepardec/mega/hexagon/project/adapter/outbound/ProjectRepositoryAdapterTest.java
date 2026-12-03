package com.gepardec.mega.hexagon.project.adapter.outbound;

import com.gepardec.mega.hexagon.project.domain.model.Project;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import io.quarkus.test.TestTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
@TestTransaction
class ProjectRepositoryAdapterTest {

    @Inject
    ProjectRepositoryAdapter projectRepositoryAdapter;

    @Test
    void saveAll_andFindAllByIds_shouldPersistAndLoadLeistungsnachweisEnabled() {
        ProjectId id = ProjectId.generate();
        Project project = new Project(id, 88, "Test", LocalDate.now(), null, true, false, Set.of());

        projectRepositoryAdapter.saveAll(List.of(project));

        List<Project> loaded = projectRepositoryAdapter.findAllByIds(Set.of(id));
        assertThat(loaded).hasSize(1);
        assertThat(loaded.getFirst().leistungsnachweisEnabled()).isFalse();
    }

    @Test
    void saveAll_andFindAllByIds_shouldPersistAndLoadBillableProjectWithFlagEnabled() {
        ProjectId id = ProjectId.generate();
        Project project = new Project(id, 89, "Billable", LocalDate.now(), null, true, true, Set.of());

        projectRepositoryAdapter.saveAll(List.of(project));

        List<Project> loaded = projectRepositoryAdapter.findAllByIds(Set.of(id));
        assertThat(loaded).hasSize(1);
        assertThat(loaded.getFirst().leistungsnachweisEnabled()).isTrue();
    }

    @Test
    void findById_shouldReturnProject_whenExists() {
        ProjectId id = ProjectId.generate();
        Project project = new Project(id, 90, "Findable", LocalDate.now(), null, true, true, Set.of());

        projectRepositoryAdapter.saveAll(List.of(project));

        Optional<Project> found = projectRepositoryAdapter.findById(id);
        assertThat(found).isPresent();
        assertThat(found.get().id()).isEqualTo(id);
    }

    @Test
    void findActiveIn_shouldReturnOnlyProjectsOverlappingMonth() {
        Project running = new Project(ProjectId.generate(), 91, "Running", LocalDate.of(2024, 1, 1), null, true, true, Set.of());
        Project endedBefore = new Project(ProjectId.generate(), 92, "Ended", LocalDate.of(2023, 1, 1), LocalDate.of(2024, 5, 31), true, true, Set.of());
        Project startsAfter = new Project(ProjectId.generate(), 93, "Future", LocalDate.of(2024, 7, 1), null, true, true, Set.of());
        projectRepositoryAdapter.saveAll(List.of(running, endedBefore, startsAfter));

        List<Project> found = projectRepositoryAdapter.findActiveIn(YearMonth.of(2024, 6));

        assertThat(found).extracting(Project::id)
                .contains(running.id())
                .doesNotContain(endedBefore.id(), startsAfter.id());
    }

    @Test
    void findById_shouldReturnEmpty_whenUnknown() {
        Optional<Project> found = projectRepositoryAdapter.findById(ProjectId.generate());

        assertThat(found).isEmpty();
    }
}
