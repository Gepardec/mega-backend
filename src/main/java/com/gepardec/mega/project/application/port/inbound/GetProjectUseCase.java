package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.project.domain.model.Project;

import java.util.Optional;

public interface GetProjectUseCase {

    Optional<Project> execute(GetProjectQuery query);
}
