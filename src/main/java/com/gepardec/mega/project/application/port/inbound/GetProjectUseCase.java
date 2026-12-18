package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.shared.domain.model.ProjectId;

import java.util.Optional;

public interface GetProjectUseCase {

    Optional<Project> execute(ProjectId projectId);
}
