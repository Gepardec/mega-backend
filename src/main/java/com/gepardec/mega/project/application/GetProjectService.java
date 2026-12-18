package com.gepardec.mega.project.application;

import com.gepardec.mega.project.application.port.inbound.GetProjectQuery;
import com.gepardec.mega.project.application.port.inbound.GetProjectUseCase;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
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
    public Optional<Project> execute(GetProjectQuery query) {
        return projectRepository.findById(query.projectId());
    }
}
