package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepProjectRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectTask;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepProjectTaskPort;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectTask;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectTaskQuery;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.List;
import java.util.Objects;

@ApplicationScoped
public class ZepProjectTaskAdapter implements ZepProjectTaskPort {

    private final ZepProjectRestClient zepProjectRestClient;
    private final ZepProjectTaskMapper mapper;

    @Inject
    public ZepProjectTaskAdapter(@RestClient ZepProjectRestClient zepProjectRestClient, ZepProjectTaskMapper mapper) {
        this.zepProjectRestClient = zepProjectRestClient;
        this.mapper = mapper;
    }

    @Override
    public List<ProjectTask> fetchTasks(ProjectTaskQuery query) {
        Objects.requireNonNull(query, "query must not be null");
        // The REST client leaves out a null query parameter, so without a name search ZEP returns all tasks
        String nameSearch = query.nameSearch().orElse(null);

        return query.projectZepIds().stream()
                .flatMap(projectZepId -> {
                    Log.debugf("Fetching tasks of ZEP project %d (name search: %s)", projectZepId, nameSearch);
                    return fetchTasks(projectZepId, nameSearch).stream();
                })
                .map(mapper::toDomain)
                .toList();
    }

    private List<ZepProjectTask> fetchTasks(int projectZepId, String nameSearch) {
        return ZepPaging.fetchAll(page -> zepProjectRestClient.getProjectTasks(projectZepId, nameSearch, page)
                                // A project without tasks answers 404; treat it as an empty last page
                                .onFailure(ZepProjectTaskAdapter::isNotFound)
                                .recoverWithItem(() -> new ZepResponse<>(List.of(), new ZepResponse.Links(null, null))))
                .await().indefinitely();
    }

    private static boolean isNotFound(Throwable throwable) {
        return throwable instanceof WebApplicationException e
                && e.getResponse().getStatus() == Response.Status.NOT_FOUND.getStatusCode();
    }
}
