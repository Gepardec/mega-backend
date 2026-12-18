package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;

import java.util.Objects;

public record SetLeistungsnachweisEnabledCommand(ProjectId projectId, UserId actorId, boolean enabled) {

    public SetLeistungsnachweisEnabledCommand {
        Objects.requireNonNull(projectId, "projectId must not be null");
        Objects.requireNonNull(actorId, "actorId must not be null");
    }
}
