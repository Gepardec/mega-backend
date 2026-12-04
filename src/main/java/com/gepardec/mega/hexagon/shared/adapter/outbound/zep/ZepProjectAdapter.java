package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.hexagon.project.domain.model.ZepProjectProfile;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepProjectRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectEmployee;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.YearMonth;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class ZepProjectAdapter implements ZepProjectPort {

    @RestClient
    ZepProjectRestClient zepProjectRestClient;

    @Inject
    ZepProjectMapper mapper;

    @Override
    public List<ZepProjectProfile> fetchAll() {
        return ZepPaging.fetchAll(page -> zepProjectRestClient.getProjectByStartEnd(null, null, page), "projects")
                .await().indefinitely()
                .stream()
                .map(mapper::toProfile)
                .toList();
    }

    @Override
    public List<String> fetchLeadUsernames(int zepId) {
        // No activity filter here — we want all current leads
        return fetchProjectEmployees(zepId).await().indefinitely().stream()
                .filter(this::isLead)
                .map(ZepProjectEmployee::username)
                .toList();
    }

    @Override
    public Set<ZepUsername> fetchMemberUsernames(int zepId, YearMonth month) {
        return fetchMemberUsernamesAsync(zepId, month).await().indefinitely();
    }

    @Override
    public Uni<Set<ZepUsername>> fetchMemberUsernamesAsync(int zepId, YearMonth month) {
        return fetchProjectEmployees(zepId)
                .map(projectEmployees -> projectEmployees.stream()
                        .filter(projectEmployee -> projectEmployee.isActive(month))
                        .toList())
                .map(this::toUsernames);
    }

    private Uni<List<ZepProjectEmployee>> fetchProjectEmployees(int zepId) {
        return ZepPaging.fetchAll(page -> zepProjectRestClient.getProjectEmployees(zepId, page), "project employees");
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
