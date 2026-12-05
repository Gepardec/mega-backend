package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;

public interface SetLeistungsnachweisEnabledUseCase {
    Project execute(ProjectId projectId, UserId actorId, boolean enabled);
}
