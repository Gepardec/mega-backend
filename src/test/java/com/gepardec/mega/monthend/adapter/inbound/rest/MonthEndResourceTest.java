package com.gepardec.mega.monthend.adapter.inbound.rest;

import com.gepardec.mega.generated.model.CompleteProjectLeadMonthEndTasksRequestDto;
import com.gepardec.mega.generated.model.CreateClarificationRequestDto;
import com.gepardec.mega.generated.model.GenerateMonthEndPrematurelyRequestDto;
import com.gepardec.mega.generated.model.MonthEndClarificationKindDto;
import com.gepardec.mega.generated.model.MonthEndClarificationStatusDto;
import com.gepardec.mega.generated.model.MonthEndOverviewClarificationEntryDto;
import com.gepardec.mega.generated.model.MonthEndStatusOverviewDto;
import com.gepardec.mega.generated.model.MonthEndTaskCompletionDto;
import com.gepardec.mega.generated.model.MonthEndTaskStatusDto;
import com.gepardec.mega.generated.model.MonthEndTaskTypeDto;
import com.gepardec.mega.generated.model.ResolveClarificationRequestDto;
import com.gepardec.mega.generated.model.UpdateClarificationTextRequestDto;
import com.gepardec.mega.monthend.application.port.inbound.CompleteEmployeeMonthEndTasksCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteEmployeeMonthEndTasksUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndTaskCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteMonthEndTaskUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CompleteProjectLeadMonthEndTasksCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteProjectLeadMonthEndTasksUseCase;
import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.CreateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.DeleteMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.DeleteMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.GetMonthEndStatusOverviewQuery;
import com.gepardec.mega.monthend.application.port.inbound.GetMonthEndStatusOverviewUseCase;
import com.gepardec.mega.monthend.application.port.inbound.GetPayrollMonthQuery;
import com.gepardec.mega.monthend.application.port.inbound.GetPayrollMonthUseCase;
import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationCommand;
import com.gepardec.mega.monthend.application.port.inbound.PrematureMonthEndPreparationUseCase;
import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationCommand;
import com.gepardec.mega.monthend.application.port.inbound.UpdateMonthEndClarificationUseCase;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndStatusOverview;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskStatus;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.project.application.port.inbound.GetProjectReferencesQuery;
import com.gepardec.mega.project.application.port.inbound.GetProjectReferencesUseCase;
import com.gepardec.mega.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.ProjectRef;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.inbound.GetUserReferencesQuery;
import com.gepardec.mega.user.application.port.inbound.GetUserReferencesUseCase;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestSecurity(user = "test")
class MonthEndResourceTest {

    private static final int UNKNOWN_CAPACITY_STATUS = 404;
    private static final YearMonth MONTH = YearMonth.of(2026, 3);
    private static final YearMonth PREVIOUS_PAYROLL_MONTH = YearMonth.of(2026, 2);
    private static final YearMonth CURRENT_PAYROLL_MONTH = YearMonth.of(2026, 3);
    private static final ProjectId PROJECT_ID = ProjectId.of(Instancio.create(UUID.class));
    private static final String PROJECT_NAME = "Test Project";
    private static final UserId EMPLOYEE_ID = UserId.of(Instancio.create(UUID.class));
    private static final UserId PROJECT_LEAD_ID = UserId.of(Instancio.create(UUID.class));
    private static final MonthEndTaskId TASK_ID = MonthEndTaskId.of(Instancio.create(UUID.class));
    private static final MonthEndClarificationId CLARIFICATION_ID = MonthEndClarificationId.of(Instancio.create(UUID.class));
    private static final Instant CREATED_AT = Instant.parse("2026-03-20T08:15:00Z");

    @InjectMock
    AuthenticatedActorContext authenticatedActorContext;

    @InjectMock
    GetPayrollMonthUseCase getPayrollMonthUseCase;

    @InjectMock
    GetMonthEndStatusOverviewUseCase getMonthEndStatusOverviewUseCase;

    @InjectMock
    PrematureMonthEndPreparationUseCase prematureMonthEndPreparationUseCase;

    @InjectMock
    CreateMonthEndClarificationUseCase createMonthEndClarificationUseCase;

    @InjectMock
    CompleteMonthEndTaskUseCase completeMonthEndTaskUseCase;

    @InjectMock
    CompleteProjectLeadMonthEndTasksUseCase completeProjectLeadMonthEndTasksUseCase;

    @InjectMock
    CompleteEmployeeMonthEndTasksUseCase completeEmployeeMonthEndTasksUseCase;

    @InjectMock
    UpdateMonthEndClarificationUseCase updateMonthEndClarificationUseCase;

    @InjectMock
    CompleteMonthEndClarificationUseCase completeMonthEndClarificationUseCase;

    @InjectMock
    DeleteMonthEndClarificationUseCase deleteMonthEndClarificationUseCase;

    @InjectMock
    GetUserReferencesUseCase getUserReferencesUseCase;

    @InjectMock
    GetProjectReferencesUseCase getProjectReferencesUseCase;

    @BeforeEach
    void setUp() {
        when(authenticatedActorContext.userId()).thenReturn(EMPLOYEE_ID);
        when(authenticatedActorContext.hasRole(Role.PROJECT_LEAD)).thenReturn(false);
        when(getUserReferencesUseCase.execute(any(GetUserReferencesQuery.class))).thenReturn(List.of(employeeRef(), projectLeadRef()));
        when(getProjectReferencesUseCase.execute(any(GetProjectReferencesQuery.class))).thenReturn(List.of(projectRef()));
    }

    @Test
    void getPayrollMonth_shouldReturnPreviousMonthInEmployeeCapacity() {
        allowRoles(Role.EMPLOYEE);
        when(getPayrollMonthUseCase.execute(new GetPayrollMonthQuery(EMPLOYEE_ID, Capacity.EMPLOYEE))).thenReturn(PREVIOUS_PAYROLL_MONTH);

        YearMonth response = given()
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/payroll-month")
                .then()
                .statusCode(200)
                .extract()
                .as(YearMonth.class);

        assertThat(response).isEqualTo(PREVIOUS_PAYROLL_MONTH);
        verify(getPayrollMonthUseCase).execute(new GetPayrollMonthQuery(EMPLOYEE_ID, Capacity.EMPLOYEE));
    }

    @Test
    void getPayrollMonth_shouldReturnCurrentMonthInEmployeeCapacity() {
        allowRoles(Role.EMPLOYEE);
        when(getPayrollMonthUseCase.execute(new GetPayrollMonthQuery(EMPLOYEE_ID, Capacity.EMPLOYEE))).thenReturn(CURRENT_PAYROLL_MONTH);

        YearMonth response = given()
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/payroll-month")
                .then()
                .statusCode(200)
                .extract()
                .as(YearMonth.class);

        assertThat(response).isEqualTo(CURRENT_PAYROLL_MONTH);
    }

    @Test
    void getPayrollMonth_shouldServeProjectLeadInBothCapacities() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        when(getPayrollMonthUseCase.execute(new GetPayrollMonthQuery(PROJECT_LEAD_ID, Capacity.CONTROLLING))).thenReturn(PREVIOUS_PAYROLL_MONTH);
        when(getPayrollMonthUseCase.execute(new GetPayrollMonthQuery(PROJECT_LEAD_ID, Capacity.EMPLOYEE))).thenReturn(CURRENT_PAYROLL_MONTH);

        YearMonth leadResponse = given()
                .queryParam("capacity", "CONTROLLING")
                .get("/monthend/payroll-month")
                .then()
                .statusCode(200)
                .extract()
                .as(YearMonth.class);
        YearMonth employeeResponse = given()
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/payroll-month")
                .then()
                .statusCode(200)
                .extract()
                .as(YearMonth.class);

        assertThat(leadResponse).isEqualTo(PREVIOUS_PAYROLL_MONTH);
        assertThat(employeeResponse).isEqualTo(CURRENT_PAYROLL_MONTH);
    }

    @Test
    void getPayrollMonth_shouldRejectControllingCapacityWithoutProjectLeadRole() {
        allowRoles(Role.EMPLOYEE);

        given()
                .queryParam("capacity", "CONTROLLING")
                .get("/monthend/payroll-month")
                .then()
                .statusCode(403);

        verifyNoInteractions(getPayrollMonthUseCase);
    }

    @Test
    @TestSecurity
    void getPayrollMonth_shouldRejectUnauthenticatedRequest() {
        given()
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/payroll-month")
                .then()
                .statusCode(401);

        verifyNoInteractions(getPayrollMonthUseCase);
    }

    @Test
    void getPayrollMonth_shouldRejectMissingCapacity() {
        allowRoles(Role.EMPLOYEE);

        given()
                .get("/monthend/payroll-month")
                .then()
                .statusCode(400);

        verifyNoInteractions(getPayrollMonthUseCase);
    }

    @ParameterizedTest
    @ValueSource(strings = {"MANAGER", "PROJECT_LEAD"})
    void getPayrollMonth_shouldRejectUnknownCapacityWithClientError(String capacity) {
        allowRoles(Role.EMPLOYEE);

        given()
                .queryParam("capacity", capacity)
                .get("/monthend/payroll-month")
                .then()
                .statusCode(UNKNOWN_CAPACITY_STATUS);

        verifyNoInteractions(getPayrollMonthUseCase);
    }

    @Test
    void getPayrollMonth_shouldNotServeRemovedRoleSuffixedPaths() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);

        given().get("/monthend/payroll-month/employee").then().statusCode(404);
        given().get("/monthend/payroll-month/project-lead").then().statusCode(404);
    }

    @Test
    void getMonthEndStatusOverview_shouldReturnMappedOverviewInEmployeeCapacity() {
        allowRoles(Role.EMPLOYEE);
        MonthEndClarification clarification = projectLeadClarification("Please revisit the supporting evidence.");
        MonthEndStatusOverview overview = new MonthEndStatusOverview(
                EMPLOYEE_ID,
                MONTH,
                List.of(MonthEndTask.create(
                        MonthEndTaskId.of(Instancio.create(UUID.class)),
                        MONTH,
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        PROJECT_ID,
                        EMPLOYEE_ID,
                        Set.of(EMPLOYEE_ID)
                )),
                List.of(clarification)
        );
        when(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE))).thenReturn(overview);

        MonthEndStatusOverviewDto response = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndStatusOverviewDto.class);

        assertThat(response.getMonth()).isEqualTo(MONTH.toString());
        assertThat(response.getTasks()).singleElement().satisfies(entry -> {
            assertThat(entry.getProject().getId()).isEqualTo(PROJECT_ID.value());
            assertThat(entry.getSubjectEmployee().getId()).isEqualTo(EMPLOYEE_ID.value());
            assertThat(entry.getCanComplete()).isTrue();
        });
        assertThat(response.getClarifications()).singleElement().satisfies(clarificationEntry -> {
            assertThat(clarificationEntry.getSubjectEmployee().getId()).isEqualTo(EMPLOYEE_ID.value());
            assertThat(clarificationEntry.getCreatedBy().getId()).isEqualTo(PROJECT_LEAD_ID.value());
            assertThat(clarificationEntry.getResolvedBy()).isNull();
            assertThat(clarificationEntry.getCanResolve()).isTrue();
            assertThat(clarificationEntry.getCanEditText()).isFalse();
            assertThat(clarificationEntry.getCanDelete()).isFalse();
        });
        verify(getMonthEndStatusOverviewUseCase).execute(new GetMonthEndStatusOverviewQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE));
    }

    @Test
    void getMonthEndStatusOverview_shouldSendExplicitNullCompletedByForOpenTask() {
        allowRoles(Role.EMPLOYEE);
        MonthEndStatusOverview overview = new MonthEndStatusOverview(
                EMPLOYEE_ID,
                MONTH,
                List.of(MonthEndTask.create(
                        TASK_ID,
                        MONTH,
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        PROJECT_ID,
                        EMPLOYEE_ID,
                        Set.of(EMPLOYEE_ID)
                )),
                List.of()
        );
        when(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE))).thenReturn(overview);

        Map<String, Object> entry = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("tasks[0]");

        assertThat(entry)
                .containsEntry("status", "OPEN")
                .containsEntry("completedBy", null);
    }

    @Test
    void getMonthEndStatusOverview_shouldReturnEmployeeCapacityViewForProjectLead() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        MonthEndClarification clarification = leadSelfProjectLevelClarification("Own employee-page clarification.");
        MonthEndStatusOverview overview = new MonthEndStatusOverview(
                PROJECT_LEAD_ID,
                MONTH,
                List.of(MonthEndTask.create(
                        MonthEndTaskId.of(Instancio.create(UUID.class)),
                        MONTH,
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        PROJECT_ID,
                        PROJECT_LEAD_ID,
                        Set.of(PROJECT_LEAD_ID)
                )),
                List.of(clarification)
        );
        when(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(PROJECT_LEAD_ID, MONTH, Capacity.EMPLOYEE))).thenReturn(overview);

        MonthEndStatusOverviewDto response = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndStatusOverviewDto.class);

        assertThat(response.getMonth()).isEqualTo(MONTH.toString());
        assertThat(response.getTasks()).singleElement().satisfies(entry -> {
            assertThat(entry.getProject().getId()).isEqualTo(PROJECT_ID.value());
            assertThat(entry.getSubjectEmployee().getId()).isEqualTo(PROJECT_LEAD_ID.value());
            assertThat(entry.getCanComplete()).isTrue();
        });
        assertThat(response.getClarifications()).singleElement().satisfies(clarificationEntry -> {
            assertThat(clarificationEntry.getSubjectEmployee()).isNull();
            assertThat(clarificationEntry.getCreatedBy().getId()).isEqualTo(PROJECT_LEAD_ID.value());
        });
        verify(getMonthEndStatusOverviewUseCase).execute(new GetMonthEndStatusOverviewQuery(PROJECT_LEAD_ID, MONTH, Capacity.EMPLOYEE));
    }

    @Test
    void getMonthEndStatusOverview_shouldReturnMappedOverviewInControllingCapacity() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        MonthEndClarification resolvedClarification = employeeClarification("Everything is clarified.")
                .resolve(PROJECT_LEAD_ID, "Confirmed by project lead.", CREATED_AT.plusSeconds(600));
        MonthEndStatusOverview overview = new MonthEndStatusOverview(
                PROJECT_LEAD_ID,
                MONTH,
                List.of(MonthEndTask.create(
                        MonthEndTaskId.of(Instancio.create(UUID.class)),
                        MONTH,
                        MonthEndTaskType.ABRECHNUNG,
                        PROJECT_ID,
                        null,
                        Set.of(PROJECT_LEAD_ID)
                )),
                List.of(resolvedClarification)
        );
        when(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(PROJECT_LEAD_ID, MONTH, Capacity.CONTROLLING))).thenReturn(overview);

        MonthEndStatusOverviewDto response = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "CONTROLLING")
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndStatusOverviewDto.class);

        assertThat(response.getMonth()).isEqualTo(MONTH.toString());
        assertThat(response.getTasks()).singleElement().satisfies(entry -> {
            assertThat(entry.getProject().getId()).isEqualTo(PROJECT_ID.value());
            assertThat(entry.getSubjectEmployee()).isNull();
            assertThat(entry.getCanComplete()).isTrue();
        });
        assertThat(response.getClarifications()).singleElement().satisfies(clarificationEntry -> {
            assertThat(clarificationEntry.getSubjectEmployee().getId()).isEqualTo(EMPLOYEE_ID.value());
            assertThat(clarificationEntry.getCreatedBy().getId()).isEqualTo(EMPLOYEE_ID.value());
            assertThat(clarificationEntry.getResolvedBy().getId()).isEqualTo(PROJECT_LEAD_ID.value());
            assertThat(clarificationEntry.getCanResolve()).isFalse();
            assertThat(clarificationEntry.getCanEditText()).isFalse();
            assertThat(clarificationEntry.getCanDelete()).isFalse();
        });
        verify(getMonthEndStatusOverviewUseCase).execute(new GetMonthEndStatusOverviewQuery(PROJECT_LEAD_ID, MONTH, Capacity.CONTROLLING));
    }

    @Test
    void getMonthEndStatusOverview_shouldOfferLeadsOwnReviewOnlyInControllingCapacity() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        MonthEndTask ownReview = MonthEndTask.create(
                MonthEndTaskId.of(Instancio.create(UUID.class)),
                MONTH,
                MonthEndTaskType.PROJECT_LEAD_REVIEW,
                PROJECT_ID,
                PROJECT_LEAD_ID,
                Set.of(PROJECT_LEAD_ID)
        );
        MonthEndStatusOverview overview = new MonthEndStatusOverview(PROJECT_LEAD_ID, MONTH, List.of(ownReview), List.of());
        when(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(PROJECT_LEAD_ID, MONTH, Capacity.EMPLOYEE))).thenReturn(overview);
        when(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(PROJECT_LEAD_ID, MONTH, Capacity.CONTROLLING))).thenReturn(overview);

        MonthEndStatusOverviewDto employeeView = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndStatusOverviewDto.class);
        MonthEndStatusOverviewDto leadView = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "CONTROLLING")
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndStatusOverviewDto.class);

        assertThat(employeeView.getTasks()).singleElement().satisfies(entry -> assertThat(entry.getCanComplete()).isFalse());
        assertThat(leadView.getTasks()).singleElement().satisfies(entry -> assertThat(entry.getCanComplete()).isTrue());
    }

    @Test
    void getMonthEndStatusOverview_shouldWriteMonthAsYearMonthString() {
        allowRoles(Role.EMPLOYEE);
        when(getMonthEndStatusOverviewUseCase.execute(new GetMonthEndStatusOverviewQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE)))
                .thenReturn(new MonthEndStatusOverview(EMPLOYEE_ID, MONTH, List.of(), List.of()));

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(200)
                .body("month", equalTo("2026-03"));
    }

    @Test
    void completeEmployeeMonthEndTasks_shouldRejectMalformedMonth() {
        allowRoles(Role.EMPLOYEE);

        given()
                .accept(ContentType.JSON)
                .post("/monthend/{month}/my-tasks/complete", "not-a-month")
                .then()
                .statusCode(400);

        verifyNoInteractions(completeEmployeeMonthEndTasksUseCase);
    }

    @Test
    void generateMonthEndPrematurely_shouldRejectMalformedBodyMonth() {
        allowRoles(Role.EMPLOYEE);

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("month", "2026-13", "clarificationText", "Leaving early."))
                .post("/monthend/generate-prematurely")
                .then()
                .statusCode(400);

        verifyNoInteractions(prematureMonthEndPreparationUseCase);
    }

    @Test
    void getMonthEndStatusOverview_shouldRejectControllingCapacityWithoutProjectLeadRole() {
        allowRoles(Role.EMPLOYEE);

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "CONTROLLING")
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(403);

        verifyNoInteractions(getMonthEndStatusOverviewUseCase);
    }

    @Test
    void getMonthEndStatusOverview_shouldRejectMissingCapacity() {
        allowRoles(Role.EMPLOYEE);

        given()
                .accept(ContentType.JSON)
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(400);

        verifyNoInteractions(getMonthEndStatusOverviewUseCase);
    }

    @Test
    void getMonthEndStatusOverview_shouldRejectMalformedMonth() {
        allowRoles(Role.EMPLOYEE);

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/monthend/{month}/status-overview", "2026-13")
                .then()
                .statusCode(400);

        verifyNoInteractions(getMonthEndStatusOverviewUseCase);
    }

    @ParameterizedTest
    @ValueSource(strings = {"MANAGER", "PROJECT_LEAD"})
    void getMonthEndStatusOverview_shouldRejectUnknownCapacityWithClientError(String capacity) {
        allowRoles(Role.EMPLOYEE);

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", capacity)
                .get("/monthend/{month}/status-overview", MONTH.toString())
                .then()
                .statusCode(UNKNOWN_CAPACITY_STATUS);

        verifyNoInteractions(getMonthEndStatusOverviewUseCase);
    }

    @Test
    void getMonthEndStatusOverview_shouldNotServeRemovedRoleSuffixedPaths() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);

        given().get("/monthend/{month}/status-overview/employee", MONTH.toString()).then().statusCode(404);
        given().get("/monthend/{month}/status-overview/project-lead", MONTH.toString()).then().statusCode(404);
    }

    @Test
    void generateMonthEndPrematurely_shouldReturnNoContent() {
        allowRoles(Role.EMPLOYEE);
        GenerateMonthEndPrematurelyRequestDto request = new GenerateMonthEndPrematurelyRequestDto()
                .month(MONTH)
                .clarificationText("Leaving early.");

        given()
                .contentType(ContentType.JSON)
                .body(request)
                .post("/monthend/generate-prematurely")
                .then()
                .statusCode(204);

        verify(prematureMonthEndPreparationUseCase).execute(new PrematureMonthEndPreparationCommand(MONTH, EMPLOYEE_ID, "Leaving early."));
    }

    @Test
    void generateMonthEndPrematurely_shouldRejectMissingClarificationText() {
        allowRoles(Role.EMPLOYEE);

        given()
                .contentType(ContentType.JSON)
                .body(Map.of("month", MONTH.toString()))
                .post("/monthend/generate-prematurely")
                .then()
                .statusCode(400);

        verifyNoInteractions(prematureMonthEndPreparationUseCase);
    }

    @Test
    void generateMonthEndPrematurely_shouldRejectBlankClarificationText() {
        allowRoles(Role.EMPLOYEE);

        given()
                .contentType(ContentType.JSON)
                .body(Map.of(
                        "month", MONTH.toString(),
                        "clarificationText", " "
                ))
                .post("/monthend/generate-prematurely")
                .then()
                .statusCode(400);

        verifyNoInteractions(prematureMonthEndPreparationUseCase);
    }

    @Test
    void createMonthEndClarification_shouldReturnCreatedClarificationForEmployee() {
        allowRoles(Role.EMPLOYEE);
        CreateClarificationRequestDto request = new CreateClarificationRequestDto()
                .month(MONTH)
                .projectId(PROJECT_ID.value())
                .subjectEmployeeId(EMPLOYEE_ID.value())
                .text("Need support.");
        MonthEndClarification clarification = employeeClarification("Need support.");
        when(createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        EMPLOYEE_ID,
                        EMPLOYEE_ID,
                        "Need support.",
                        null
                )
        )).thenReturn(clarification);

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(request)
                .post("/monthend/clarifications")
                .then()
                .statusCode(201)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getProjectId()).isEqualTo(PROJECT_ID.value());
        assertThat(response.getCreatedBy().getId()).isEqualTo(EMPLOYEE_ID.value());
        assertThat(response.getSubjectEmployee().getId()).isEqualTo(EMPLOYEE_ID.value());
        assertThat(response.getText()).isEqualTo("Need support.");
        assertThat(response.getCanEditText()).isTrue();
        assertThat(response.getCanDelete()).isTrue();
        assertThat(response.getCanResolve()).isTrue();
        verify(createMonthEndClarificationUseCase).execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        EMPLOYEE_ID,
                        EMPLOYEE_ID,
                        "Need support.",
                        null
                )
        );
    }

    @Test
    void createMonthEndClarification_shouldReturnForbidden_whenUseCaseRejectsNonLeadOmittedSubject() {
        allowRoles(Role.EMPLOYEE);
        CreateClarificationRequestDto request = new CreateClarificationRequestDto()
                .month(MONTH)
                .projectId(PROJECT_ID.value())
                .text("Project-level attempt.");
        when(createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        null,
                        EMPLOYEE_ID,
                        "Project-level attempt.",
                        null
                )
        )).thenThrow(new DomainException(ErrorCode.FORBIDDEN, "actor not authorized"));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(request)
                .post("/monthend/clarifications")
                .then()
                .statusCode(403);
    }

    @Test
    void createMonthEndClarification_shouldReturnCreatedClarificationForLeadWithSubjectEmployee() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        CreateClarificationRequestDto request = new CreateClarificationRequestDto()
                .month(MONTH)
                .projectId(PROJECT_ID.value())
                .subjectEmployeeId(EMPLOYEE_ID.value())
                .text("Please fix the evidence.");
        MonthEndClarification clarification = projectLeadClarification("Please fix the evidence.");
        when(createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        EMPLOYEE_ID,
                        PROJECT_LEAD_ID,
                        "Please fix the evidence.",
                        null
                )
        )).thenReturn(clarification);

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(request)
                .post("/monthend/clarifications")
                .then()
                .statusCode(201)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getProjectId()).isEqualTo(PROJECT_ID.value());
        assertThat(response.getCreatedBy().getId()).isEqualTo(PROJECT_LEAD_ID.value());
        assertThat(response.getSubjectEmployee().getId()).isEqualTo(EMPLOYEE_ID.value());
        assertThat(response.getText()).isEqualTo("Please fix the evidence.");
        verify(createMonthEndClarificationUseCase).execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        EMPLOYEE_ID,
                        PROJECT_LEAD_ID,
                        "Please fix the evidence.",
                        null
                )
        );
    }

    @Test
    void createMonthEndClarification_shouldCreateProjectLevelClarificationWhenLeadOmitsSubjectEmployee() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        CreateClarificationRequestDto request = new CreateClarificationRequestDto()
                .month(MONTH)
                .projectId(PROJECT_ID.value())
                .text("Project-level follow-up.");
        MonthEndClarification clarification = leadProjectLevelClarification("Project-level follow-up.");
        when(createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        null,
                        PROJECT_LEAD_ID,
                        "Project-level follow-up.",
                        null
                )
        )).thenReturn(clarification);

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(request)
                .post("/monthend/clarifications")
                .then()
                .statusCode(201)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getCreatedBy().getId()).isEqualTo(PROJECT_LEAD_ID.value());
        assertThat(response.getSubjectEmployee()).isNull();
        assertThat(response.getText()).isEqualTo("Project-level follow-up.");
        verify(createMonthEndClarificationUseCase).execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        null,
                        PROJECT_LEAD_ID,
                        "Project-level follow-up.",
                        null
                )
        );
    }

    @Test
    void createMonthEndClarification_shouldPassProvidedSubjectEmployeeThroughUnchanged() {
        allowRoles(Role.EMPLOYEE);
        CreateClarificationRequestDto request = new CreateClarificationRequestDto()
                .month(MONTH)
                .projectId(PROJECT_ID.value())
                .subjectEmployeeId(PROJECT_LEAD_ID.value())
                .text("Foreign subject.");
        when(createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        PROJECT_LEAD_ID,
                        EMPLOYEE_ID,
                        "Foreign subject.",
                        null
                )
        )).thenReturn(employeeClarification("Foreign subject."));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(request)
                .post("/monthend/clarifications")
                .then()
                .statusCode(201);

        verify(createMonthEndClarificationUseCase).execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        PROJECT_LEAD_ID,
                        EMPLOYEE_ID,
                        "Foreign subject.",
                        null
                )
        );
    }

    @Test
    void createMonthEndClarification_shouldReturnForbidden_whenUseCaseRejectsActor() {
        allowRoles(Role.EMPLOYEE);
        CreateClarificationRequestDto request = new CreateClarificationRequestDto()
                .month(MONTH)
                .projectId(PROJECT_ID.value())
                .subjectEmployeeId(PROJECT_LEAD_ID.value())
                .text("Not allowed.");
        when(createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        PROJECT_LEAD_ID,
                        EMPLOYEE_ID,
                        "Not allowed.",
                        null
                )
        )).thenThrow(new DomainException(ErrorCode.FORBIDDEN, "actor not authorized"));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(request)
                .post("/monthend/clarifications")
                .then()
                .statusCode(403);
    }

    @Test
    void completeMonthEndTask_shouldReturnNotFoundErrorBodyWhenUseCaseSignalsMissingTask() {
        allowRoles(Role.EMPLOYEE);
        when(completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(TASK_ID, EMPLOYEE_ID)))
                .thenThrow(new DomainException(ErrorCode.TASK_NOT_FOUND, "month-end task not found"));

        given()
                .accept(ContentType.JSON)
                .post("/monthend/tasks/{taskId}/complete", TASK_ID.value())
                .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("code", equalTo("TASK_NOT_FOUND"))
                .body("detail", equalTo("month-end task not found"));
    }

    @Test
    void completeMonthEndTask_shouldReturnServerErrorWithoutCodeOrDetail_whenStoredTaskBreaksStructuralRule() {
        allowRoles(Role.EMPLOYEE);
        // Loading a stored DONE task without a completing actor fails in the record's compact constructor.
        when(completeMonthEndTaskUseCase.execute(new CompleteMonthEndTaskCommand(TASK_ID, EMPLOYEE_ID))).thenAnswer(invocation -> new MonthEndTask(
                TASK_ID,
                MONTH,
                MonthEndTaskType.ABRECHNUNG,
                PROJECT_ID,
                null,
                Set.of(EMPLOYEE_ID),
                MonthEndTaskStatus.DONE,
                null
        ));

        given()
                .accept(ContentType.JSON)
                .post("/monthend/tasks/{taskId}/complete", TASK_ID.value())
                .then()
                .statusCode(500)
                .contentType("application/problem+json")
                .body("code", nullValue())
                .body("detail", nullValue());
    }

    @Test
    void completeProjectLeadMonthEndTasks_shouldReturnCompletedTasks() {
        allowRoles(Role.PROJECT_LEAD);
        List<MonthEndTask> tasks = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            tasks.add(
                    new MonthEndTask(
                            MonthEndTaskId.of(Instancio.create(UUID.class)),
                            MONTH,
                            MonthEndTaskType.PROJECT_LEAD_REVIEW,
                            PROJECT_ID,
                            EMPLOYEE_ID,
                            Set.of(PROJECT_LEAD_ID),
                            MonthEndTaskStatus.DONE,
                            PROJECT_LEAD_ID));
        }

        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        when(completeProjectLeadMonthEndTasksUseCase.execute(new CompleteProjectLeadMonthEndTasksCommand(MONTH, PROJECT_ID, MonthEndTaskType.PROJECT_LEAD_REVIEW, PROJECT_LEAD_ID)))
                .thenReturn(tasks);

        MonthEndTaskCompletionDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CompleteProjectLeadMonthEndTasksRequestDto()
                        .type(MonthEndTaskTypeDto.PROJECT_LEAD_REVIEW))
                .post("/monthend/{month}/projects/{projectId}/tasks/complete", MONTH.toString(), PROJECT_ID.value())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndTaskCompletionDto.class);

        assertThat(response.getCompleted()).hasSize(5).allSatisfy(task -> {
            assertThat(task.getMonth()).isEqualTo(MONTH.toString());
            assertThat(task.getType()).isEqualTo(MonthEndTaskTypeDto.PROJECT_LEAD_REVIEW);
            assertThat(task.getProjectId()).isEqualTo(PROJECT_ID.value());
            assertThat(task.getStatus()).isEqualTo(MonthEndTaskStatusDto.DONE);
        });

        verify(completeProjectLeadMonthEndTasksUseCase).execute(new CompleteProjectLeadMonthEndTasksCommand(MONTH, PROJECT_ID, MonthEndTaskType.PROJECT_LEAD_REVIEW, PROJECT_LEAD_ID));
    }

    @Test
    void completeProjectLeadMonthEndTasks_shouldReturnEmptyCompletedList_whenEligibleActorHasNoOpenTasksOfType() {
        allowRoles(Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        when(completeProjectLeadMonthEndTasksUseCase.execute(new CompleteProjectLeadMonthEndTasksCommand(MONTH, PROJECT_ID, MonthEndTaskType.LEISTUNGSNACHWEIS, PROJECT_LEAD_ID)))
                .thenReturn(List.of());

        MonthEndTaskCompletionDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CompleteProjectLeadMonthEndTasksRequestDto()
                        .type(MonthEndTaskTypeDto.LEISTUNGSNACHWEIS))
                .post("/monthend/{month}/projects/{projectId}/tasks/complete", MONTH.toString(), PROJECT_ID.value())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndTaskCompletionDto.class);

        assertThat(response.getCompleted()).isEmpty();
    }

    @Test
    void completeProjectLeadMonthEndTasks_shouldReturnForbidden_whenActorIsNotEligibleOnRequestedType() {
        allowRoles(Role.PROJECT_LEAD);

        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        doThrow(new DomainException(ErrorCode.FORBIDDEN, "actor not authorized: " + PROJECT_LEAD_ID.value()))
                .when(completeProjectLeadMonthEndTasksUseCase)
                .execute(new CompleteProjectLeadMonthEndTasksCommand(MONTH, PROJECT_ID, MonthEndTaskType.LEISTUNGSNACHWEIS, PROJECT_LEAD_ID));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CompleteProjectLeadMonthEndTasksRequestDto()
                        .type(MonthEndTaskTypeDto.LEISTUNGSNACHWEIS))
                .post("/monthend/{month}/projects/{projectId}/tasks/complete", MONTH.toString(), PROJECT_ID.value())
                .then()
                .statusCode(403);
    }

    @Test
    void completeProjectLeadMonthEndTasks_shouldReturnUnprocessable_whenTypeIsEmployeeTimeCheck() {
        allowRoles(Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        doThrow(new DomainException(ErrorCode.TASK_TYPE_NOT_BULK_COMPLETABLE, "task type EMPLOYEE_TIME_CHECK cannot be bulk completed by a project lead"))
                .when(completeProjectLeadMonthEndTasksUseCase)
                .execute(new CompleteProjectLeadMonthEndTasksCommand(MONTH, PROJECT_ID, MonthEndTaskType.EMPLOYEE_TIME_CHECK, PROJECT_LEAD_ID));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CompleteProjectLeadMonthEndTasksRequestDto()
                        .type(MonthEndTaskTypeDto.EMPLOYEE_TIME_CHECK))
                .post("/monthend/{month}/projects/{projectId}/tasks/complete", MONTH.toString(), PROJECT_ID.value())
                .then()
                .statusCode(422)
                .body("code", equalTo("TASK_TYPE_NOT_BULK_COMPLETABLE"));
    }

    @Test
    void completeProjectLeadMonthEndTasks_shouldReturnUnprocessable_whenTypeIsAbrechnung() {
        allowRoles(Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        doThrow(new DomainException(ErrorCode.TASK_TYPE_NOT_BULK_COMPLETABLE, "task type ABRECHNUNG cannot be bulk completed by a project lead"))
                .when(completeProjectLeadMonthEndTasksUseCase)
                .execute(new CompleteProjectLeadMonthEndTasksCommand(MONTH, PROJECT_ID, MonthEndTaskType.ABRECHNUNG, PROJECT_LEAD_ID));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CompleteProjectLeadMonthEndTasksRequestDto()
                        .type(MonthEndTaskTypeDto.ABRECHNUNG))
                .post("/monthend/{month}/projects/{projectId}/tasks/complete", MONTH.toString(), PROJECT_ID.value())
                .then()
                .statusCode(422)
                .body("code", equalTo("TASK_TYPE_NOT_BULK_COMPLETABLE"));
    }

    @Test
    void completeProjectLeadMonthEndTasks_shouldReturnForbidden_whenProjectIsUnknown() {
        allowRoles(Role.PROJECT_LEAD);
        ProjectId unknownProjectId = ProjectId.of(Instancio.create(UUID.class));

        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        doThrow(new DomainException(ErrorCode.FORBIDDEN, "actor not authorized: " + PROJECT_LEAD_ID.value()))
                .when(completeProjectLeadMonthEndTasksUseCase)
                .execute(new CompleteProjectLeadMonthEndTasksCommand(MONTH, unknownProjectId, MonthEndTaskType.PROJECT_LEAD_REVIEW, PROJECT_LEAD_ID));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CompleteProjectLeadMonthEndTasksRequestDto()
                        .type(MonthEndTaskTypeDto.PROJECT_LEAD_REVIEW))
                .post("/monthend/{month}/projects/{projectId}/tasks/complete", MONTH.toString(), unknownProjectId.value())
                .then()
                .statusCode(403);
    }

    @Test
    void completeProjectLeadMonthEndTasks_shouldReturnForbidden_whenActorDoesNotLeadProject() {
        allowRoles(Role.PROJECT_LEAD);

        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        doThrow(new DomainException(ErrorCode.FORBIDDEN, "actor not authorized: " + PROJECT_LEAD_ID.value()))
                .when(completeProjectLeadMonthEndTasksUseCase)
                .execute(new CompleteProjectLeadMonthEndTasksCommand(MONTH, PROJECT_ID, MonthEndTaskType.PROJECT_LEAD_REVIEW, PROJECT_LEAD_ID));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CompleteProjectLeadMonthEndTasksRequestDto()
                        .type(MonthEndTaskTypeDto.PROJECT_LEAD_REVIEW))
                .post("/monthend/{month}/projects/{projectId}/tasks/complete", MONTH.toString(), PROJECT_ID.value())
                .then()
                .statusCode(403);
    }

    @Test
    void completeProjectLeadMonthEndTasks_shouldRejectUser_whenUserIsNotProjectLead() {
        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CompleteProjectLeadMonthEndTasksRequestDto()
                        .type(MonthEndTaskTypeDto.PROJECT_LEAD_REVIEW))
                .post("/monthend/{month}/projects/{projectId}/tasks/complete", MONTH.toString(), PROJECT_ID.value())
                .then()
                .statusCode(403);

        verifyNoInteractions(completeProjectLeadMonthEndTasksUseCase);
    }

    @Test
    void completeEmployeeMonthEndTasks_shouldCompleteAllTimeChecksOfMonth() {
        allowRoles(Role.EMPLOYEE);
        List<MonthEndTask> tasks = List.of(
                MonthEndTask.create(
                        MonthEndTaskId.of(Instancio.create(UUID.class)),
                        MONTH,
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        PROJECT_ID,
                        EMPLOYEE_ID,
                        Set.of(EMPLOYEE_ID)
                ).complete(EMPLOYEE_ID)
        );
        when(completeEmployeeMonthEndTasksUseCase.execute(new CompleteEmployeeMonthEndTasksCommand(MONTH, EMPLOYEE_ID)))
                .thenReturn(tasks);

        MonthEndTaskCompletionDto response = given()
                .accept(ContentType.JSON)
                .post("/monthend/{month}/my-tasks/complete", MONTH.toString())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndTaskCompletionDto.class);

        assertThat(response.getCompleted()).singleElement().satisfies(task -> {
            assertThat(task.getMonth()).isEqualTo(MONTH.toString());
            assertThat(task.getType()).isEqualTo(MonthEndTaskTypeDto.EMPLOYEE_TIME_CHECK);
            assertThat(task.getProjectId()).isEqualTo(PROJECT_ID.value());
            assertThat(task.getStatus()).isEqualTo(MonthEndTaskStatusDto.DONE);
        });
        verify(completeEmployeeMonthEndTasksUseCase).execute(new CompleteEmployeeMonthEndTasksCommand(MONTH, EMPLOYEE_ID));
    }

    @Test
    void completeEmployeeMonthEndTasks_shouldIgnoreLegacyProjectIdBody() {
        allowRoles(Role.EMPLOYEE);
        when(completeEmployeeMonthEndTasksUseCase.execute(new CompleteEmployeeMonthEndTasksCommand(MONTH, EMPLOYEE_ID)))
                .thenReturn(List.of());

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(Map.of("projectId", PROJECT_ID.value()))
                .post("/monthend/{month}/my-tasks/complete", MONTH.toString())
                .then()
                .statusCode(200);

        verify(completeEmployeeMonthEndTasksUseCase).execute(new CompleteEmployeeMonthEndTasksCommand(MONTH, EMPLOYEE_ID));
    }

    @Test
    void completeEmployeeMonthEndTasks_shouldRejectCallerWithoutEmployeeRole() {
        given()
                .accept(ContentType.JSON)
                .post("/monthend/{month}/my-tasks/complete", MONTH.toString())
                .then()
                .statusCode(403);

        verifyNoInteractions(completeEmployeeMonthEndTasksUseCase);
    }

    @Test
    void updateMonthEndClarificationText_shouldReturnUpdatedClarification() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        MonthEndClarification clarification = projectLeadClarification("Updated by lead.");
        when(updateMonthEndClarificationUseCase.execute(new UpdateMonthEndClarificationCommand(CLARIFICATION_ID, PROJECT_LEAD_ID, "Updated by lead.")))
                .thenReturn(clarification);

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new UpdateClarificationTextRequestDto().text("Updated by lead."))
                .put("/monthend/clarifications/{clarificationId}/text", CLARIFICATION_ID.value())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getClarificationId()).isEqualTo(CLARIFICATION_ID.value());
        assertThat(response.getCreatedBy().getId()).isEqualTo(PROJECT_LEAD_ID.value());
        assertThat(response.getText()).isEqualTo("Updated by lead.");
        assertThat(response.getCanEditText()).isTrue();
        assertThat(response.getCanDelete()).isTrue();
        assertThat(response.getCanResolve()).isTrue();
        verify(updateMonthEndClarificationUseCase).execute(new UpdateMonthEndClarificationCommand(CLARIFICATION_ID, PROJECT_LEAD_ID, "Updated by lead."));
    }

    @Test
    void resolveMonthEndClarification_shouldReturnResolvedClarificationForLeadRole() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        MonthEndClarification clarification = employeeClarification("Need help.")
                .resolve(PROJECT_LEAD_ID, "Handled.", Instant.parse("2026-03-21T10:30:00Z"));
        when(completeMonthEndClarificationUseCase.execute(new CompleteMonthEndClarificationCommand(CLARIFICATION_ID, PROJECT_LEAD_ID, "Handled.")))
                .thenReturn(clarification);

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new ResolveClarificationRequestDto().resolutionNote("Handled."))
                .post("/monthend/clarifications/{clarificationId}/resolve", CLARIFICATION_ID.value())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getClarificationId()).isEqualTo(CLARIFICATION_ID.value());
        assertThat(response.getResolvedBy().getId()).isEqualTo(PROJECT_LEAD_ID.value());
        assertThat(response.getResolutionNote()).isEqualTo("Handled.");
        assertThat(response.getCanResolve()).isFalse();
        assertThat(response.getCanEditText()).isFalse();
        assertThat(response.getCanDelete()).isFalse();
        verify(completeMonthEndClarificationUseCase).execute(new CompleteMonthEndClarificationCommand(CLARIFICATION_ID, PROJECT_LEAD_ID, "Handled."));
    }

    @Test
    void createMonthEndClarification_shouldPassStatedKindToUseCaseAndReturnIt() {
        allowRoles(Role.EMPLOYEE);
        when(createMonthEndClarificationUseCase.execute(
                new CreateMonthEndClarificationCommand(
                        MONTH,
                        PROJECT_ID,
                        EMPLOYEE_ID,
                        EMPLOYEE_ID,
                        "Need support.",
                        MonthEndClarificationKind.CLARIFICATION
                )
        ))
                .thenReturn(employeeClarification("Need support."));

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(Map.of(
                        "month", MONTH.toString(),
                        "projectId", PROJECT_ID.value().toString(),
                        "subjectEmployeeId", EMPLOYEE_ID.value().toString(),
                        "kind", "CLARIFICATION",
                        "text", "Need support."
                ))
                .post("/monthend/clarifications")
                .then()
                .statusCode(201)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getKind()).isEqualTo(MonthEndClarificationKindDto.CLARIFICATION);
        assertThat(response.getStatus()).isEqualTo(MonthEndClarificationStatusDto.OPEN);
    }

    @Test
    void createMonthEndClarification_shouldReturnInfoNoteWithoutStatus_whenKindOmitted() {
        allowRoles(Role.EMPLOYEE);
        when(createMonthEndClarificationUseCase.execute(new CreateMonthEndClarificationCommand(MONTH, PROJECT_ID, EMPLOYEE_ID, EMPLOYEE_ID, "Waiting.", null)))
                .thenReturn(employeeInfoNote("Waiting."));

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CreateClarificationRequestDto()
                        .month(MONTH)
                        .projectId(PROJECT_ID.value())
                        .subjectEmployeeId(EMPLOYEE_ID.value())
                        .text("Waiting."))
                .post("/monthend/clarifications")
                .then()
                .statusCode(201)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getKind()).isEqualTo(MonthEndClarificationKindDto.INFO);
        assertThat(response.getStatus()).isNull();
        assertThat(response.getCanResolve()).isFalse();
        assertThat(response.getCanEditText()).isTrue();
        assertThat(response.getCanDelete()).isTrue();
    }

    @Test
    void createMonthEndClarification_shouldReturn400_whenKindIsUnknown() {
        allowRoles(Role.EMPLOYEE);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(Map.of(
                        "month", MONTH.toString(),
                        "projectId", PROJECT_ID.value().toString(),
                        "subjectEmployeeId", EMPLOYEE_ID.value().toString(),
                        "kind", "QUESTION",
                        "text", "Need support."
                ))
                .post("/monthend/clarifications")
                .then()
                .statusCode(400);

        verifyNoInteractions(createMonthEndClarificationUseCase);
    }

    @Test
    void resolveMonthEndClarification_shouldReturn409_whenClarificationIsInfoNote() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        when(completeMonthEndClarificationUseCase.execute(new CompleteMonthEndClarificationCommand(CLARIFICATION_ID, PROJECT_LEAD_ID, null)))
                .thenThrow(new DomainException(ErrorCode.CLARIFICATION_NOT_RESOLVABLE, "info notes cannot be resolved"));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new ResolveClarificationRequestDto())
                .post("/monthend/clarifications/{clarificationId}/resolve", CLARIFICATION_ID.value())
                .then()
                .statusCode(409)
                .body("code", equalTo("CLARIFICATION_NOT_RESOLVABLE"));
    }

    @Test
    void resolveMonthEndClarification_shouldAllowCreatorToResolveOwnClarification() {
        allowRoles(Role.EMPLOYEE);
        when(authenticatedActorContext.userId()).thenReturn(EMPLOYEE_ID);
        MonthEndClarification resolved = employeeClarification("Need help.")
                .resolve(EMPLOYEE_ID, null, Instant.parse("2026-03-21T10:30:00Z"));
        when(completeMonthEndClarificationUseCase.execute(new CompleteMonthEndClarificationCommand(CLARIFICATION_ID, EMPLOYEE_ID, null))).thenReturn(resolved);

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new ResolveClarificationRequestDto())
                .post("/monthend/clarifications/{clarificationId}/resolve", CLARIFICATION_ID.value())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getStatus()).isEqualTo(MonthEndClarificationStatusDto.DONE);
        assertThat(response.getResolvedBy().getId()).isEqualTo(EMPLOYEE_ID.value());
    }

    @Test
    void resolveMonthEndClarification_shouldRenderSystemActorAsMegaSystem() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        MonthEndClarification clarification = MonthEndClarification.createBySystem(
                        CLARIFICATION_ID, MONTH, PROJECT_ID, EMPLOYEE_ID, Set.of(PROJECT_LEAD_ID), "Absent.", CREATED_AT)
                .resolve(PROJECT_LEAD_ID, "Handled.", Instant.parse("2026-03-21T10:30:00Z"));
        when(completeMonthEndClarificationUseCase.execute(new CompleteMonthEndClarificationCommand(CLARIFICATION_ID, PROJECT_LEAD_ID, "Handled.")))
                .thenReturn(clarification);
        when(getUserReferencesUseCase.execute(any(GetUserReferencesQuery.class))).thenReturn(List.of(
                employeeRef(), projectLeadRef(), new UserRef(SystemActor.USER_ID, FullName.of("MEGA", "System"), null)));

        MonthEndOverviewClarificationEntryDto response = given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new ResolveClarificationRequestDto().resolutionNote("Handled."))
                .post("/monthend/clarifications/{clarificationId}/resolve", CLARIFICATION_ID.value())
                .then()
                .statusCode(200)
                .extract()
                .as(MonthEndOverviewClarificationEntryDto.class);

        assertThat(response.getCreatedBy().getId()).isEqualTo(SystemActor.USER_ID.value());
        assertThat(response.getCreatedBy().getFullName()).isEqualTo("MEGA System");
    }

    @Test
    void createMonthEndClarification_shouldRejectBlankText_withViolationOnTextField() {
        allowRoles(Role.EMPLOYEE);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CreateClarificationRequestDto()
                        .month(MONTH)
                        .projectId(PROJECT_ID.value())
                        .subjectEmployeeId(EMPLOYEE_ID.value())
                        .text(" "))
                .post("/monthend/clarifications")
                .then()
                .statusCode(400)
                .body("code", nullValue())
                .body("violations.field", hasItem("text"))
                .body("violations.in", hasItem("body"));

        verifyNoInteractions(createMonthEndClarificationUseCase);
    }

    @Test
    void updateMonthEndClarificationText_shouldRejectBlankText_withViolationOnTextField() {
        allowRoles(Role.EMPLOYEE);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new UpdateClarificationTextRequestDto().text(""))
                .put("/monthend/clarifications/{clarificationId}/text", CLARIFICATION_ID.value())
                .then()
                .statusCode(400)
                .body("code", nullValue())
                .body("violations.field", hasItem("text"))
                .body("violations.in", hasItem("body"));

        verifyNoInteractions(updateMonthEndClarificationUseCase);
    }

    @Test
    void deleteMonthEndClarification_shouldReturn204WhenCreatorDeletesOwnClarification() {
        allowRoles(Role.EMPLOYEE);

        given()
                .delete("/monthend/clarifications/{clarificationId}", CLARIFICATION_ID.value())
                .then()
                .statusCode(204);

        verify(deleteMonthEndClarificationUseCase).execute(new DeleteMonthEndClarificationCommand(CLARIFICATION_ID, EMPLOYEE_ID));
    }

    @Test
    void deleteMonthEndClarification_shouldReturn403WhenNonCreatorAttemptsDelete() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new DomainException(ErrorCode.FORBIDDEN, "actor is not allowed to delete this clarification"))
                .when(deleteMonthEndClarificationUseCase).execute(new DeleteMonthEndClarificationCommand(CLARIFICATION_ID, EMPLOYEE_ID));

        given()
                .delete("/monthend/clarifications/{clarificationId}", CLARIFICATION_ID.value())
                .then()
                .statusCode(403)
                .body("code", equalTo("FORBIDDEN"));
    }

    @Test
    void deleteMonthEndClarification_shouldReturn404WhenClarificationNotFound() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new DomainException(ErrorCode.CLARIFICATION_NOT_FOUND, "clarification not found: " + CLARIFICATION_ID.value()))
                .when(deleteMonthEndClarificationUseCase).execute(new DeleteMonthEndClarificationCommand(CLARIFICATION_ID, EMPLOYEE_ID));

        given()
                .delete("/monthend/clarifications/{clarificationId}", CLARIFICATION_ID.value())
                .then()
                .statusCode(404)
                .body("code", equalTo("CLARIFICATION_NOT_FOUND"));
    }

    @Test
    void deleteMonthEndClarification_shouldReturn409WhenClarificationIsClosed() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new DomainException(ErrorCode.CLARIFICATION_CLOSED, "done clarifications cannot be deleted"))
                .when(deleteMonthEndClarificationUseCase).execute(new DeleteMonthEndClarificationCommand(CLARIFICATION_ID, EMPLOYEE_ID));

        given()
                .delete("/monthend/clarifications/{clarificationId}", CLARIFICATION_ID.value())
                .then()
                .statusCode(409)
                .body("code", equalTo("CLARIFICATION_CLOSED"));
    }

    @Test
    void updateMonthEndClarificationText_shouldReturn409WhenClarificationIsClosed() {
        allowRoles(Role.EMPLOYEE);
        when(updateMonthEndClarificationUseCase.execute(new UpdateMonthEndClarificationCommand(CLARIFICATION_ID, EMPLOYEE_ID, "Late edit.")))
                .thenThrow(new DomainException(ErrorCode.CLARIFICATION_CLOSED, "done clarifications cannot be edited"));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new UpdateClarificationTextRequestDto().text("Late edit."))
                .put("/monthend/clarifications/{clarificationId}/text", CLARIFICATION_ID.value())
                .then()
                .statusCode(409)
                .body("code", equalTo("CLARIFICATION_CLOSED"));
    }

    @Test
    void createMonthEndClarification_shouldReturn422WhenSubjectEmployeeIsNotAssignedToProject() {
        allowRoles(Role.EMPLOYEE);
        when(createMonthEndClarificationUseCase.execute(new CreateMonthEndClarificationCommand(MONTH, PROJECT_ID, EMPLOYEE_ID, EMPLOYEE_ID, "Need support.", null)))
                .thenThrow(new DomainException(ErrorCode.EMPLOYEE_NOT_ASSIGNED_TO_PROJECT, "employee is not assigned"));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CreateClarificationRequestDto()
                        .month(MONTH)
                        .projectId(PROJECT_ID.value())
                        .subjectEmployeeId(EMPLOYEE_ID.value())
                        .text("Need support."))
                .post("/monthend/clarifications")
                .then()
                .statusCode(422)
                .body("code", equalTo("EMPLOYEE_NOT_ASSIGNED_TO_PROJECT"));
    }

    @Test
    void createMonthEndClarification_shouldReturn422WhenProjectHasNoEligibleLead() {
        allowRoles(Role.EMPLOYEE);
        when(createMonthEndClarificationUseCase.execute(new CreateMonthEndClarificationCommand(MONTH, PROJECT_ID, EMPLOYEE_ID, EMPLOYEE_ID, "Need support.", null)))
                .thenThrow(new DomainException(ErrorCode.NO_ELIGIBLE_PROJECT_LEAD, "project has no active project lead"));

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(new CreateClarificationRequestDto()
                        .month(MONTH)
                        .projectId(PROJECT_ID.value())
                        .subjectEmployeeId(EMPLOYEE_ID.value())
                        .text("Need support."))
                .post("/monthend/clarifications")
                .then()
                .statusCode(422)
                .body("code", equalTo("NO_ELIGIBLE_PROJECT_LEAD"));
    }

    private void allowRoles(Role... roles) {
        Set<Role> roleSet = Set.of(roles);
        when(authenticatedActorContext.roles()).thenReturn(roleSet);
        for (Capacity capacity : Capacity.values()) {
            if (!roleSet.contains(capacity.requiredRole())) {
                doThrow(new DomainException(ErrorCode.FORBIDDEN, "missing role for capacity " + capacity))
                        .when(authenticatedActorContext).requireCapacity(capacity);
            }
        }
    }

    private MonthEndClarification employeeClarification(String text) {
        return MonthEndClarification.create(
                CLARIFICATION_ID,
                MONTH,
                PROJECT_ID,
                EMPLOYEE_ID,
                EMPLOYEE_ID,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(PROJECT_LEAD_ID),
                text,
                CREATED_AT
        );
    }

    private MonthEndClarification employeeInfoNote(String text) {
        return MonthEndClarification.create(
                CLARIFICATION_ID,
                MONTH,
                PROJECT_ID,
                EMPLOYEE_ID,
                EMPLOYEE_ID, SourceSystem.MEGA, null,
                Set.of(PROJECT_LEAD_ID),
                text,
                CREATED_AT
        );
    }

    private MonthEndClarification projectLeadClarification(String text) {
        return MonthEndClarification.create(
                CLARIFICATION_ID,
                MONTH,
                PROJECT_ID,
                EMPLOYEE_ID,
                PROJECT_LEAD_ID, SourceSystem.MEGA, null,
                Set.of(PROJECT_LEAD_ID),
                text,
                CREATED_AT
        );
    }

    private MonthEndClarification leadProjectLevelClarification(String text) {
        return MonthEndClarification.create(
                CLARIFICATION_ID,
                MONTH,
                PROJECT_ID,
                null,
                PROJECT_LEAD_ID, SourceSystem.MEGA, null,
                Set.of(PROJECT_LEAD_ID),
                text,
                CREATED_AT
        );
    }

    private MonthEndClarification leadSelfProjectLevelClarification(String text) {
        return MonthEndClarification.create(
                CLARIFICATION_ID,
                MONTH,
                PROJECT_ID,
                null,
                PROJECT_LEAD_ID, SourceSystem.MEGA, null,
                Set.of(PROJECT_LEAD_ID),
                text,
                CREATED_AT
        );
    }

    private ProjectRef projectRef() {
        return new ProjectRef(PROJECT_ID, 77, PROJECT_NAME);
    }


    private UserRef employeeRef() {
        return new UserRef(EMPLOYEE_ID, FullName.of("Test", "Employee"), ZepUsername.of("test.employee"));
    }

    private UserRef projectLeadRef() {
        return new UserRef(PROJECT_LEAD_ID, FullName.of("Test", "Project Lead"), ZepUsername.of("test.projectlead"));
    }

}
