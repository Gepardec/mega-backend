package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.ProjectRef;

import java.time.YearMonth;
import java.util.List;
import java.util.Set;

public interface GetProjectReferencesUseCase {

    List<ProjectRef> execute(Set<ProjectId> projectIds, YearMonth month);
}
