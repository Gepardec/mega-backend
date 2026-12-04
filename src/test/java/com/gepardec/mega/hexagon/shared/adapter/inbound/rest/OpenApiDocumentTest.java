package com.gepardec.mega.hexagon.shared.adapter.inbound.rest;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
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
}
