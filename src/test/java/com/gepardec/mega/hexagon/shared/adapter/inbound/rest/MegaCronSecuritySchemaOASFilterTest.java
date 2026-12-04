package com.gepardec.mega.hexagon.shared.adapter.inbound.rest;

import io.quarkus.test.junit.QuarkusTest;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class MegaCronSecuritySchemaOASFilterTest {

    @ConfigProperty(name = "mega.oauth.issuer")
    String issuer;

    @ConfigProperty(name = "mega.oauth.scope")
    String scope;

    @Test
    void openApiDocument_megaCron_shouldUseIssuerTokenUrl() {
        given()
                .get("/openapi?format=json")
                .then().statusCode(200)
                .body("components.securitySchemes.'mega-cron'.flows.clientCredentials.tokenUrl",
                        equalTo(issuer + "/protocol/openid-connect/token"));
    }

    @Test
    void openApiDocument_bearerAuth_shouldUseIssuerUrlsAndConfiguredScopes() {
        given()
                .get("/openapi?format=json")
                .then().statusCode(200)
                .body("components.securitySchemes.bearerAuth.flows.authorizationCode.authorizationUrl",
                        equalTo(issuer + "/protocol/openid-connect/auth"))
                .body("components.securitySchemes.bearerAuth.flows.authorizationCode.tokenUrl",
                        equalTo(issuer + "/protocol/openid-connect/token"))
                .body("components.securitySchemes.bearerAuth.flows.authorizationCode.scopes.keySet()",
                        containsInAnyOrder(Arrays.stream(scope.split("\\s+")).toArray()));
    }
}
