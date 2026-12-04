package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepProjectRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectTask;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepProjectTaskPort;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectTask;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.List;
import java.util.Objects;
import java.util.Set;

@ApplicationScoped
public class ZepProjectTaskAdapter implements ZepProjectTaskPort {

    /** Narrows ZEP's answer to candidates; the exact name rule is applied in the domain. */
    private static final String SEARCH = "reisepauschale";

    private final ZepProjectRestClient zepProjectRestClient;
    private final ZepProjectTaskMapper mapper;

    @Inject
    public ZepProjectTaskAdapter(@RestClient ZepProjectRestClient zepProjectRestClient, ZepProjectTaskMapper mapper) {
        this.zepProjectRestClient = zepProjectRestClient;
        this.mapper = mapper;
    }

    @Override
    public List<ProjectTask> fetchTasks(Set<Integer> projectZepIds) {
        Objects.requireNonNull(projectZepIds, "projectZepIds must not be null");

        return projectZepIds.stream()
                .flatMap(projectZepId -> {
                    Log.debugf("Fetching travel-allowance task candidates for ZEP project %d", projectZepId);
                    return fetchTaskCandidates(projectZepId).stream();
                })
                .map(mapper::toDomain)
                .toList();
    }

    private List<ZepProjectTask> fetchTaskCandidates(int projectZepId) {
        return ZepPaging.<ZepProjectTask>fetchAll(page -> zepProjectRestClient.getProjectTasks(projectZepId, SEARCH, page)
                                // A project without tasks answers 404; treat it as an empty last page
                                .onFailure(ZepProjectTaskAdapter::isNotFound)
                                .recoverWithItem(() -> new ZepResponse<>(List.of(), new ZepResponse.Links(null, null))),
                        "project tasks")
                .await().indefinitely();
    }

    private static boolean isNotFound(Throwable throwable) {
        return throwable instanceof WebApplicationException e
                && e.getResponse().getStatus() == Response.Status.NOT_FOUND.getStatusCode();
    }
}
