package com.gepardec.mega.shared.adapter.inbound.rest;

import com.gepardec.mega.generated.model.LeistungsnachweisToggleRequestDto;
import com.gepardec.mega.generated.model.ProblemDto;
import com.gepardec.mega.generated.model.ViolationDto;
import com.gepardec.mega.project.application.port.inbound.GetProjectSettingsUseCase;
import com.gepardec.mega.project.application.port.inbound.SetLeistungsnachweisEnabledCommand;
import com.gepardec.mega.project.application.port.inbound.SetLeistungsnachweisEnabledUseCase;
import com.gepardec.mega.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.jboss.resteasy.reactive.ClientWebApplicationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;

/**
 * Pins the error contract on the wire: every error is an {@code application/problem+json} body that
 * deserializes into the generated {@link ProblemDto}.
 */
@QuarkusTest
class ProblemContractTest {

    private static final String PROBLEM_JSON = "application/problem+json";
    private static final UserId ACTOR_ID = UserId.of(UUID.randomUUID());
    private static final ProjectId PROJECT_ID = ProjectId.of(UUID.randomUUID());

    @InjectMock
    AuthenticatedActorContext authenticatedActorContext;

    @InjectMock
    GetProjectSettingsUseCase getProjectSettingsUseCase;

    @InjectMock
    SetLeistungsnachweisEnabledUseCase setLeistungsnachweisEnabledUseCase;

    @BeforeEach
    void setUp() {
        when(authenticatedActorContext.userId()).thenReturn(ACTOR_ID);
    }

    @Test
    @TestSecurity(user = "test")
    void domainNotFound_shouldBeProblemWithCodeAndDetail() {
        allowRoles(Role.PROJECT_COORDINATOR);
        when(setLeistungsnachweisEnabledUseCase.execute(new SetLeistungsnachweisEnabledCommand(PROJECT_ID, ACTOR_ID, true)))
                .thenThrow(new DomainException(ErrorCode.PROJECT_NOT_FOUND, "project not found: " + PROJECT_ID.value()));
        String path = "/projects/" + PROJECT_ID.value() + "/leistungsnachweis-enabled";

        Response response = given()
                .accept(ContentType.JSON)
                .contentType(ContentType.JSON)
                .body(new LeistungsnachweisToggleRequestDto().enabled(true))
                .put(path);

        ProblemDto problem = problemOf(response, 404);
        assertThat(problem.getTitle()).isEqualTo("Not Found");
        assertThat(problem.getInstance()).isEqualTo(path);
        assertThat(problem.getCode()).isEqualTo("PROJECT_NOT_FOUND");
        assertThat(problem.getDetail()).isEqualTo("project not found: " + PROJECT_ID.value());
        assertThat(response.jsonPath().getMap("$")).doesNotContainKey("type");
    }

    @Test
    @TestSecurity(user = "test")
    void malformedPathValue_shouldBeProblemWithoutCodeOrViolations() {
        allowRoles(Role.EMPLOYEE);

        Response response = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/{month}/status-overview", "2026-13");

        ProblemDto problem = problemOf(response, 400);
        assertThat(problem.getCode()).isNull();
        assertThat(problem.getViolations()).isEmpty();
    }

    @Test
    @TestSecurity(user = "test")
    void beanValidation_shouldBeProblemWithBodyViolationAndNoCode() {
        allowRoles(Role.PROJECT_COORDINATOR);

        Response response = given()
                .accept(ContentType.JSON)
                .contentType(ContentType.JSON)
                .body("{}")
                .put("/projects/" + PROJECT_ID.value() + "/leistungsnachweis-enabled");

        ProblemDto problem = problemOf(response, 400);
        assertThat(problem.getCode()).isNull();
        assertThat(problem.getViolations())
                .extracting(ViolationDto::getField, ViolationDto::getIn)
                .containsExactly(tuple("enabled", ViolationDto.InEnum.BODY));
    }

    @Test
    @TestSecurity(user = "test")
    void malformedBodyValue_shouldBeProblemWithoutCodeOrViolations() {
        allowRoles(Role.PROJECT_COORDINATOR);

        Response response = given()
                .accept(ContentType.JSON)
                .contentType(ContentType.JSON)
                .body("{\"enabled\": \"maybe\"}")
                .put("/projects/" + PROJECT_ID.value() + "/leistungsnachweis-enabled");

        ProblemDto problem = problemOf(response, 400);
        assertThat(problem.getCode()).isNull();
        assertThat(problem.getViolations()).isEmpty();
    }

    @Test
    @TestSecurity(user = "test")
    void unknownRoute_shouldBeProblemWithoutCode() {
        Response response = given()
                .accept(ContentType.JSON)
                .get("/no/such/route");

        ProblemDto problem = problemOf(response, 404);
        assertThat(problem.getCode()).isNull();
    }

    @Test
    void unauthenticated_shouldBeProblemWithoutCode() {
        Response response = given()
                .accept(ContentType.JSON)
                .get("/projects/settings");

        ProblemDto problem = problemOf(response, 401);
        assertThat(problem.getTitle()).isEqualTo("Unauthorized");
        assertThat(problem.getCode()).isNull();
    }

    @Test
    @TestSecurity(user = "test")
    void missingRole_shouldBeProblemWithForbiddenCode() {
        allowRoles(Role.EMPLOYEE);

        Response response = given()
                .accept(ContentType.JSON)
                .get("/projects/settings");

        ProblemDto problem = problemOf(response, 403);
        assertThat(problem.getTitle()).isEqualTo("Forbidden");
        assertThat(problem.getCode()).isEqualTo("FORBIDDEN");
    }

    @Test
    @TestSecurity(user = "test")
    void unexpectedFailure_shouldBeProblemWithoutDetailCodeOrInternals() {
        allowRoles(Role.PROJECT_COORDINATOR);
        when(getProjectSettingsUseCase.execute())
                .thenThrow(new IllegalStateException("SELECT * FROM secret_table"));

        Response response = given()
                .accept(ContentType.JSON)
                .get("/projects/settings");

        ProblemDto problem = problemOf(response, 500);
        assertThat(problem.getTitle()).isEqualTo("Internal Server Error");
        assertThat(problem.getDetail()).isNull();
        assertThat(problem.getCode()).isNull();
        assertThat(response.jsonPath().getMap("$")).doesNotContainKeys("stackTrace", "cause");
        assertThat(response.asString()).doesNotContain("secret_table");
    }

    @Test
    @TestSecurity(user = "test")
    void outboundHttpFailure_shouldBeBadGatewayWithoutDetailOrCode() {
        allowRoles(Role.PROJECT_COORDINATOR);
        when(getProjectSettingsUseCase.execute())
                .thenThrow(new ClientWebApplicationException(
                        "Received: 'Not Found, status code 404' when invoking: Rest Client method: 'ZepProjectRestClient#getProjects'",
                        404
                ));

        Response response = given()
                .accept(ContentType.JSON)
                .get("/projects/settings");

        ProblemDto problem = problemOf(response, 502);
        assertThat(problem.getTitle()).isEqualTo("Bad Gateway");
        assertThat(problem.getDetail()).isNull();
        assertThat(problem.getCode()).isNull();
        assertThat(response.asString()).doesNotContain("ZepProjectRestClient");
    }

    @Test
    @TestSecurity(user = "test")
    void success_shouldKeepJsonMediaType() {
        allowRoles(Role.PROJECT_COORDINATOR);
        when(getProjectSettingsUseCase.execute()).thenReturn(List.of());

        given()
                .accept(ContentType.JSON)
                .get("/projects/settings")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON);
    }

    private void allowRoles(Role... roles) {
        when(authenticatedActorContext.roles()).thenReturn(Set.of(roles));
    }

    private static ProblemDto problemOf(Response response, int status) {
        response.then()
                .statusCode(status)
                .contentType(PROBLEM_JSON);
        ProblemDto problem = response.as(ProblemDto.class);
        assertThat(problem.getStatus()).isEqualTo(status);
        return problem;
    }
}
