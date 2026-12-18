package com.gepardec.mega.project.application;

import com.gepardec.mega.project.application.port.inbound.SetLeistungsnachweisEnabledCommand;
import com.gepardec.mega.project.application.port.inbound.SetLeistungsnachweisEnabledUseCase;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
@Transactional
public class SetLeistungsnachweisEnabledService implements SetLeistungsnachweisEnabledUseCase {

    private final ProjectRepository projectRepository;

    @Inject
    public SetLeistungsnachweisEnabledService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    public Project execute(SetLeistungsnachweisEnabledCommand command) {
        Project project = projectRepository.findById(command.projectId())
                .orElseThrow(() -> new DomainException(ErrorCode.PROJECT_NOT_FOUND, "Project not found: " + command.projectId()));

        boolean previousValue = project.leistungsnachweisEnabled();
        Project updated = project.withLeistungsnachweisEnabled(command.enabled());
        projectRepository.saveAll(List.of(updated));

        Log.infof("Leistungsnachweis for project %s changed by %s: %s -> %s",
                command.projectId(), command.actorId(), previousValue, command.enabled());

        return updated;
    }
}
