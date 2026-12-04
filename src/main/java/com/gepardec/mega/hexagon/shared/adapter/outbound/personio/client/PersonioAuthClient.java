package com.gepardec.mega.hexagon.shared.adapter.outbound.personio.client;

import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.auth.AuthResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.auth.PersonioClientToken;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@Path("/auth")
@ApplicationScoped
@RegisterRestClient(configKey = "personio-api-v1")
public interface PersonioAuthClient {

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    AuthResponse authenticate(PersonioClientToken personioClientToken);
}
