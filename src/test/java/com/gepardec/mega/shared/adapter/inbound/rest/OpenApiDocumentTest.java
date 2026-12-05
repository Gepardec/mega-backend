package com.gepardec.mega.shared.adapter.inbound.rest;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
class OpenApiDocumentTest {

    @Test
    void openApiDocument_yearMonth_isDocumentedAsYearMonthString() {
        given()
                .get("/openapi?format=json")
                .then().statusCode(200)
                .body("components.schemas.YearMonth.type", equalTo("string"))
                .body("components.schemas.YearMonth.format", equalTo("year-month"));
    }

    @Test
    void openApiDocument_oauth2SecuritySchemes_carryTokenUrlFromFilter() {
        given()
                .get("/openapi?format=json")
                .then().statusCode(200)
                .body("components.securitySchemes.bearerAuth.flows.authorizationCode.tokenUrl",
                        endsWith("/protocol/openid-connect/token"))
                .body("components.securitySchemes.'mega-cron'.flows.clientCredentials.tokenUrl",
                        endsWith("/protocol/openid-connect/token"));
    }
}
