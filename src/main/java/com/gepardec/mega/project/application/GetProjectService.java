package com.gepardec.mega.project.application;

import com.gepardec.mega.project.application.port.inbound.GetProjectUseCase;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.model.ProjectId;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.Optional;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class GetProjectService implements GetProjectUseCase {

    private final ProjectRepository projectRepository;

    @Inject
    public GetProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    public Optional<Project> execute(ProjectId projectId) {
        return projectRepository.findById(projectId);
    }
}
