package com.gepardec.mega.project.application;

import com.gepardec.mega.project.application.port.inbound.GetProjectQuery;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.model.ProjectId;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetProjectServiceTest {

    @Mock
    ProjectRepository projectRepository;

    @InjectMocks
    GetProjectService service;

    @Test
    void execute_shouldReturnProject_whenProjectHasEnded() {
        Project ended = Instancio.of(Project.class)
                .set(field(Project::endDate), LocalDate.of(2026, 1, 31))
                .set(field(Project::leistungsnachweisEnabled), false)
                .create();
        when(projectRepository.findById(ended.id())).thenReturn(Optional.of(ended));

        assertThat(service.execute(new GetProjectQuery(ended.id()))).hasValue(ended);
    }

    @Test
    void execute_shouldReturnEmpty_whenMissing() {
        ProjectId id = Instancio.create(ProjectId.class);
        when(projectRepository.findById(id)).thenReturn(Optional.empty());

        assertThat(service.execute(new GetProjectQuery(id))).isEmpty();
    }
}
