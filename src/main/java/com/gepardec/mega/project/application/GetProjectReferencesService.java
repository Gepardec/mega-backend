package com.gepardec.mega.project.application;

import com.gepardec.mega.project.application.port.inbound.GetProjectReferencesQuery;
import com.gepardec.mega.project.application.port.inbound.GetProjectReferencesUseCase;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.model.ProjectRef;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class GetProjectReferencesService implements GetProjectReferencesUseCase {

    private final ProjectRepository projectRepository;

    @Inject
    public GetProjectReferencesService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    public List<ProjectRef> execute(GetProjectReferencesQuery query) {
        if (query.projectIds().isEmpty()) {
            return List.of();
        }
        return projectRepository.findAllByIds(query.projectIds()).stream()
                .filter(project -> project.isActiveIn(query.month()))
                .map(Project::toRef)
                .toList();
    }
}
