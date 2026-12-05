package com.gepardec.mega.monthend.domain.model;

import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.YearMonth;
import java.util.Objects;
import java.util.Set;

public record MonthEndProjectContext(
        YearMonth month,
        Project project,
        Set<UserId> eligibleProjectLeadIds
) {

    public MonthEndProjectContext {
        Objects.requireNonNull(month, "month must not be null");
        Objects.requireNonNull(project, "project must not be null");
        Objects.requireNonNull(eligibleProjectLeadIds, "eligibleProjectLeadIds must not be null");

        eligibleProjectLeadIds = Set.copyOf(eligibleProjectLeadIds);
    }
}
