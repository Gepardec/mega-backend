package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.project.domain.model.Project;

import java.util.List;

public interface GetProjectSettingsUseCase {
    List<Project> execute();
}
