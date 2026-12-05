package com.gepardec.mega.hexagon.monthend.application;

import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndProjectContext;
import com.gepardec.mega.hexagon.project.domain.model.Project;
import com.gepardec.mega.hexagon.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.hexagon.shared.domain.error.DomainException;
import com.gepardec.mega.hexagon.shared.domain.error.ErrorCode;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.YearMonth;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class MonthEndProjectContextService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    @Inject
    public MonthEndProjectContextService(
            ProjectRepository projectRepository,
            UserRepository userRepository
    ) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    public MonthEndProjectContext resolve(YearMonth month, ProjectId projectId) {
        Project project = projectRepository.findById(projectId)
                .filter(candidate -> candidate.isActiveIn(month))
                .orElseThrow(() -> new DomainException(
                        ErrorCode.PROJECT_NOT_ACTIVE,
                        "month-end project context not found for project %s in %s".formatted(projectId.value(), month)
                ));

        Set<UserId> eligibleLeadIds = userRepository.findByIds(project.leads()).stream()
                .filter(lead -> lead.isActiveIn(month))
                .map(User::id)
                .collect(Collectors.toSet());

        return new MonthEndProjectContext(month, project, eligibleLeadIds);
    }
}
