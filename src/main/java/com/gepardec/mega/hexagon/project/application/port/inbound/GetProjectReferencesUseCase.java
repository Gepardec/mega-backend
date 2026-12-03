package com.gepardec.mega.hexagon.project.application.port.inbound;

import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectRef;

import java.time.YearMonth;
import java.util.List;
import java.util.Set;

public interface GetProjectReferencesUseCase {

    List<ProjectRef> getReferences(Set<ProjectId> projectIds, YearMonth month);
}
