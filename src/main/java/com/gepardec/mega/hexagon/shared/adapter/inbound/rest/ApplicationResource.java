package com.gepardec.mega.hexagon.shared.adapter.inbound.rest;

import com.gepardec.mega.hexagon.generated.api.ApplicationApi;
import com.gepardec.mega.hexagon.shared.application.configuration.BuildInfo;
import com.gepardec.mega.hexagon.shared.application.configuration.OAuthConfig;
import com.gepardec.mega.hexagon.shared.application.configuration.PersonioConfig;
import com.gepardec.mega.hexagon.shared.application.configuration.ZepConfig;
import jakarta.annotation.security.PermitAll;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;

@RequestScoped
@PermitAll
public class ApplicationResource implements ApplicationApi {

    @Inject
    OAuthConfig oAuthConfig;

    @Inject
    ZepConfig zepConfig;

    @Inject
    PersonioConfig personioConfig;

    @Inject
    BuildInfo buildInfo;

    @Inject
    ApplicationRestMapper mapper;

    @Override
    public Response getClientConfig() {
        return Response.ok(mapper.toDto(oAuthConfig, zepConfig, personioConfig)).build();
    }

    @Override
    public Response getApplicationInfo() {
        return Response.ok(mapper.toDto(buildInfo)).build();
    }
}
