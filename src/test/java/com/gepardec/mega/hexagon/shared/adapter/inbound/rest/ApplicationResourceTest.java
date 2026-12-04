package com.gepardec.mega.hexagon.shared.adapter.inbound.rest;

import com.gepardec.mega.hexagon.shared.application.configuration.OAuthConfig;
import com.gepardec.mega.hexagon.shared.application.configuration.PersonioConfig;
import com.gepardec.mega.hexagon.shared.application.configuration.ZepConfig;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasKey;
import static org.hamcrest.Matchers.not;

@QuarkusTest
class ApplicationResourceTest {

    @Inject
    OAuthConfig oAuthConfig;

    @Inject
    ZepConfig zepConfig;

    @Inject
    PersonioConfig personioConfig;

    @Test
    void getClientConfig_whenUnauthenticated_thenReturnsConfiguredValues() {
        given()
                .get("/config")
                .then().statusCode(200)
                .body("clientId", equalTo(oAuthConfig.getClientId()))
                .body("issuer", equalTo(oAuthConfig.getIssuer()))
                .body("scope", equalTo(oAuthConfig.getScope()))
                .body("zepOrigin", equalTo(zepConfig.getUrlForFrontend()))
                .body("personioOrigin", equalTo(personioConfig.getOrigin()))
                .body("$", not(hasKey("version")));
    }

    @Test
    void getApplicationInfo_whenUnauthenticated_thenReturnsIsoDateTimes() {
        var response = given()
                .get("/info")
                .then().statusCode(200)
                .body("$", not(hasKey("upTime")))
                .extract().jsonPath();

        assertThat(OffsetDateTime.parse(response.getString("buildDate"))).isNotNull();
        assertThat(OffsetDateTime.parse(response.getString("startedAt"))).isNotNull();
    }

    @Test
    void getApplicationInfo_whenCalledTwice_thenStartedAtIsStable() {
        String first = given().get("/info").then().statusCode(200).extract().path("startedAt");
        String second = given().get("/info").then().statusCode(200).extract().path("startedAt");

        assertThat(second).isEqualTo(first);
    }
}
