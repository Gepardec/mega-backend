package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.shared.domain.model.ProjectRef;

import java.util.List;

public interface GetProjectReferencesUseCase {

    List<ProjectRef> execute(GetProjectReferencesQuery query);
}
