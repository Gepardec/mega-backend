package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.hexagon.project.domain.model.ZepProjectProfile;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.zep.rest.dto.ZepProjectEmployee;
import com.gepardec.mega.zep.rest.service.ProjectService;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class ZepProjectAdapter implements ZepProjectPort {

    @Inject
    ProjectService projectService;

    @Inject
    ZepProjectMapper mapper;

    @Override
    public List<ZepProjectProfile> fetchAll() {
        return projectService.getAllProjects().stream()
                .map(mapper::toProfile)
                .toList();
    }

    @Override
    public List<String> fetchLeadUsernames(int zepId) {
        // Passing null for YearMonth skips the activity filter — we want all current leads
        return projectService.getProjectEmployeesForId(zepId, null).stream()
                .filter(this::isLead)
                .map(ZepProjectEmployee::username)
                .toList();
    }

    @Override
    public Set<ZepUsername> fetchMemberUsernames(int zepId, YearMonth month) {
        return toUsernames(projectService.getProjectEmployeesForId(zepId, month));
    }

    @Override
    public Uni<Set<ZepUsername>> fetchMemberUsernamesAsync(int zepId, YearMonth month) {
        return projectService.getProjectEmployeesForIdAsync(zepId, month).map(this::toUsernames);
    }

    private Set<ZepUsername> toUsernames(List<ZepProjectEmployee> projectEmployees) {
        return projectEmployees.stream()
                .map(ZepProjectEmployee::username)
                .filter(Objects::nonNull)
                .filter(username -> !username.isBlank())
                .map(ZepUsername::of)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private boolean isLead(ZepProjectEmployee employee) {
        // Based on ProjectEmployeesMapper: type.id() != 0 indicates a lead
        return employee.type() != null && employee.type().id() != 0;
    }
}
