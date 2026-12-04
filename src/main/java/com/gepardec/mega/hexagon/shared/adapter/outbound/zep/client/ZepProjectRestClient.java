package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProject;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectEmployee;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectTask;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import io.quarkus.rest.client.reactive.ClientQueryParam;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import org.eclipse.microprofile.rest.client.annotation.RegisterClientHeaders;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.List;

@Path("/projects")
@RegisterRestClient(configKey = "zep")
@RegisterClientHeaders(AuthHeaders.class)
@ClientQueryParam(name = "limit", value = "${mega.zep.page-size}")
@ApplicationScoped
public interface ZepProjectRestClient {

    @GET
    Uni<ZepResponse<List<ZepProject>>> getProjectByStartEnd(
            @QueryParam("start_date") String startDate,
            @QueryParam("end_date") String endDate,
            @QueryParam("page") int page
    );

    @GET
    @Path("{id}/employees")
    Uni<ZepResponse<List<ZepProjectEmployee>>> getProjectEmployees(
            @PathParam("id") int projectId,
            @QueryParam("page") int page
    );

    @GET
    @Path("{id}/tasks")
    Uni<ZepResponse<List<ZepProjectTask>>> getProjectTasks(
            @PathParam("id") int projectId,
            @QueryParam("search") String search,
            @QueryParam("page") int page
    );
}
