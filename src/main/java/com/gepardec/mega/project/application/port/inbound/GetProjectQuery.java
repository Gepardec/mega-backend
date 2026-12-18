package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.shared.domain.model.ProjectId;

import java.util.Objects;

public record GetProjectQuery(ProjectId projectId) {

    public GetProjectQuery {
        Objects.requireNonNull(projectId, "projectId must not be null");
    }
}
