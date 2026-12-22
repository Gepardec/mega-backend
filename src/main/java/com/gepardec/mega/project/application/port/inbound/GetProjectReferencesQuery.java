package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.shared.domain.model.ProjectId;

import java.time.YearMonth;
import java.util.Objects;
import java.util.Set;

public record GetProjectReferencesQuery(Set<ProjectId> projectIds, YearMonth month) {

    public GetProjectReferencesQuery {
        Objects.requireNonNull(projectIds, "projectIds must not be null");
        Objects.requireNonNull(month, "month must not be null");
    }
}
