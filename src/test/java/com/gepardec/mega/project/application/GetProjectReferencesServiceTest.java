package com.gepardec.mega.project.application;

import com.gepardec.mega.project.application.port.inbound.GetProjectReferencesQuery;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.ProjectRef;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetProjectReferencesServiceTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 2);

    @Mock
    ProjectRepository projectRepository;

    @InjectMocks
    GetProjectReferencesService service;

    @Test
    void getReferences_shouldReturnReferencesOfProjectsActiveInMonthOnly() {
        Project active = project(LocalDate.of(2025, 1, 1), null);
        Project ended = project(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 31));
        Set<ProjectId> ids = Set.of(active.id(), ended.id());
        when(projectRepository.findAllByIds(ids)).thenReturn(List.of(active, ended));

        List<ProjectRef> result = service.execute(new GetProjectReferencesQuery(ids, MONTH));

        assertThat(result).containsExactly(active.toRef());
    }

    @Test
    void getReferences_shouldReturnEmptyWithoutLookup_whenNoIdsGiven() {
        List<ProjectRef> result = service.execute(new GetProjectReferencesQuery(Set.of(), MONTH));

        assertThat(result).isEmpty();
        verifyNoInteractions(projectRepository);
    }

    private Project project(LocalDate startDate, LocalDate endDate) {
        return Instancio.of(Project.class)
                .set(field(Project::startDate), startDate)
                .set(field(Project::endDate), endDate)
                .set(field(Project::leistungsnachweisEnabled), false)
                .create();
    }
}
