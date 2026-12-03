package com.gepardec.mega.hexagon.project.application;

import com.gepardec.mega.hexagon.project.application.port.inbound.GetProjectReferencesUseCase;
import com.gepardec.mega.hexagon.project.domain.model.Project;
import com.gepardec.mega.hexagon.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectRef;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;
import java.util.List;
import java.util.Set;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class GetProjectReferencesService implements GetProjectReferencesUseCase {

    private final ProjectRepository projectRepository;

    @Inject
    public GetProjectReferencesService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    public List<ProjectRef> getReferences(Set<ProjectId> projectIds, YearMonth month) {
        if (projectIds.isEmpty()) {
            return List.of();
        }
        return projectRepository.findAllByIds(projectIds).stream()
                .filter(project -> project.isActiveIn(month))
                .map(Project::toRef)
                .toList();
    }
}
