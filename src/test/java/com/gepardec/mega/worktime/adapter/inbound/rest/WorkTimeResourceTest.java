package com.gepardec.mega.worktime.adapter.inbound.rest;

import com.gepardec.mega.generated.model.WorkTimeReportDto;
import com.gepardec.mega.generated.model.WorkTimeWarningDto;
import com.gepardec.mega.shared.application.security.AuthenticatedActorContext;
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
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeAbsenceSummaryQuery;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeAbsenceSummaryUseCase;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeHoursSummaryQuery;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeHoursSummaryUseCase;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeOfficeDaySummaryQuery;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeOfficeDaySummaryUseCase;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeWarningsQuery;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeWarningsUseCase;
import com.gepardec.mega.worktime.application.port.inbound.GetWorkTimeReportQuery;
import com.gepardec.mega.worktime.application.port.inbound.GetWorkTimeReportUseCase;
import com.gepardec.mega.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.worktime.domain.model.HoursSummary;
import com.gepardec.mega.worktime.domain.model.OfficeDaySummary;
import com.gepardec.mega.worktime.domain.model.WorkTimeEntry;
import com.gepardec.mega.worktime.domain.model.WorkTimeReport;
import com.gepardec.mega.worktime.domain.model.WorkTimeWarning;
import com.gepardec.mega.worktime.domain.model.WorkTimeWarningType;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestSecurity(user = "test")
class WorkTimeResourceTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 3);
    private static final UserId EMPLOYEE_ID = UserId.of(Instancio.create(UUID.class));
    private static final UserId PROJECT_LEAD_ID = UserId.of(Instancio.create(UUID.class));
    private static final ProjectId PROJECT_ID = ProjectId.of(Instancio.create(UUID.class));
    // An unknown enum value in the query is not matched by the generated API and surfaces as a 404.
    private static final int UNKNOWN_CAPACITY_STATUS = 404;

    @InjectMock
    AuthenticatedActorContext authenticatedActorContext;

    @InjectMock
    GetWorkTimeReportUseCase getWorkTimeReportUseCase;

    @InjectMock
    GetEmployeeWarningsUseCase getEmployeeWarningsUseCase;

    @InjectMock
    GetEmployeeAbsenceSummaryUseCase getEmployeeAbsenceSummaryUseCase;

    @InjectMock
    GetEmployeeOfficeDaySummaryUseCase getEmployeeOfficeDaySummaryUseCase;

    @InjectMock
    GetEmployeeHoursSummaryUseCase getEmployeeHoursSummaryUseCase;

    @BeforeEach
    void setUp() {
        when(authenticatedActorContext.userId()).thenReturn(EMPLOYEE_ID);
    }

    @Test
    void getWorkTimeReport_shouldReturnMappedReportInEmployeeCapacity() {
        allowRoles(Role.EMPLOYEE);
        WorkTimeReport report = new WorkTimeReport(
                MONTH,
                List.of(new WorkTimeEntry(
                        employeeRef(),
                        projectRef(),
                        12.5d,
                        1.5d,
                        20.0d
                ))
        );
        when(getWorkTimeReportUseCase.execute(new GetWorkTimeReportQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE))).thenReturn(report);

        WorkTimeReportDto response = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/worktime/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .as(WorkTimeReportDto.class);

        assertThat(response.getPayrollMonth()).isEqualTo(MONTH.toString());
        assertThat(response.getEntries()).singleElement().satisfies(entry -> {
            assertThat(entry.getEmployee().getId()).isEqualTo(EMPLOYEE_ID.value());
            assertThat(entry.getEmployee().getZepUrl()).isNotNull();
            assertThat(entry.getProject().getId()).isEqualTo(PROJECT_ID.value());
            assertThat(entry.getProject().getZepUrl()).isNotNull();
            assertThat(entry.getEmployeeMonthTotalHours()).isEqualTo(20.0d);
        });
        verify(getWorkTimeReportUseCase).execute(new GetWorkTimeReportQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE));
    }

    @Test
    void getWorkTimeReport_shouldWritePayrollMonthAsYearMonthString() {
        allowRoles(Role.EMPLOYEE);
        when(getWorkTimeReportUseCase.execute(new GetWorkTimeReportQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE)))
                .thenReturn(new WorkTimeReport(MONTH, List.of()));

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/worktime/" + MONTH)
                .then()
                .statusCode(200)
                .body("payrollMonth", equalTo(MONTH.toString()));
    }

    @Test
    void getWorkTimeReport_shouldReturnMappedReportInControllingCapacity() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        WorkTimeReport report = new WorkTimeReport(
                MONTH,
                List.of(new WorkTimeEntry(
                        employeeRef(),
                        projectRef(),
                        8.0d,
                        2.0d,
                        20.0d
                ))
        );
        when(getWorkTimeReportUseCase.execute(new GetWorkTimeReportQuery(PROJECT_LEAD_ID, MONTH, Capacity.CONTROLLING))).thenReturn(report);

        WorkTimeReportDto response = given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "CONTROLLING")
                .get("/worktime/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .as(WorkTimeReportDto.class);

        assertThat(response.getPayrollMonth()).isEqualTo(MONTH.toString());
        assertThat(response.getEntries()).singleElement().satisfies(entry -> {
            assertThat(entry.getEmployee().getId()).isEqualTo(EMPLOYEE_ID.value());
            assertThat(entry.getProject().getId()).isEqualTo(PROJECT_ID.value());
            assertThat(entry.getBillableHours()).isEqualTo(8.0d);
            assertThat(entry.getNonBillableHours()).isEqualTo(2.0d);
        });
        verify(getWorkTimeReportUseCase).execute(new GetWorkTimeReportQuery(PROJECT_LEAD_ID, MONTH, Capacity.CONTROLLING));
    }

    @Test
    void getWorkTimeReport_shouldServeProjectLeadInBothCapacities() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);
        when(authenticatedActorContext.userId()).thenReturn(PROJECT_LEAD_ID);
        when(getWorkTimeReportUseCase.execute(new GetWorkTimeReportQuery(PROJECT_LEAD_ID, MONTH, Capacity.EMPLOYEE)))
                .thenReturn(new WorkTimeReport(MONTH, List.of()));
        when(getWorkTimeReportUseCase.execute(new GetWorkTimeReportQuery(PROJECT_LEAD_ID, MONTH, Capacity.CONTROLLING)))
                .thenReturn(new WorkTimeReport(MONTH, List.of()));

        given().queryParam("capacity", "EMPLOYEE").get("/worktime/" + MONTH).then().statusCode(200);
        given().queryParam("capacity", "CONTROLLING").get("/worktime/" + MONTH).then().statusCode(200);
    }

    @Test
    void getWorkTimeReport_shouldRejectControllingCapacityWithoutProjectLeadRole() {
        allowRoles(Role.EMPLOYEE);

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "CONTROLLING")
                .get("/worktime/" + MONTH)
                .then()
                .statusCode(403)
                .body("code", equalTo("FORBIDDEN"));

        verifyNoInteractions(getWorkTimeReportUseCase);
    }

    @Test
    void getWorkTimeReport_shouldRejectEmployeeCapacityWithoutEmployeeRole() {
        allowRoles(Role.PROJECT_LEAD);

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/worktime/" + MONTH)
                .then()
                .statusCode(403);

        verifyNoInteractions(getWorkTimeReportUseCase);
    }

    @Test
    void getWorkTimeReport_shouldRejectMissingCapacity() {
        allowRoles(Role.EMPLOYEE);

        given().accept(ContentType.JSON).get("/worktime/" + MONTH).then().statusCode(400);

        verifyNoInteractions(getWorkTimeReportUseCase);
    }

    @Test
    void getWorkTimeReport_shouldRejectMalformedMonth() {
        allowRoles(Role.EMPLOYEE);

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/worktime/not-a-month")
                .then()
                .statusCode(400);

        verifyNoInteractions(getWorkTimeReportUseCase);
    }

    @ParameterizedTest
    @ValueSource(strings = {"MANAGER", "PROJECT_LEAD"})
    void getWorkTimeReport_shouldRejectUnknownCapacityWithClientError(String capacity) {
        allowRoles(Role.EMPLOYEE);

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", capacity)
                .get("/worktime/" + MONTH)
                .then()
                .statusCode(UNKNOWN_CAPACITY_STATUS);

        verifyNoInteractions(getWorkTimeReportUseCase);
    }

    @Test
    void getWorkTimeReport_shouldNotServeRemovedRoleSpecificPaths() {
        allowRoles(Role.EMPLOYEE, Role.PROJECT_LEAD);

        given().get("/worktime/employee/" + MONTH).then().statusCode(404);
        given().get("/worktime/projects/" + MONTH).then().statusCode(404);
    }

    @Test
    void getEmployeeWarnings_shouldReturnFlatWarningsForEmployeeRole() {
        allowRoles(Role.EMPLOYEE);
        LocalDate date = LocalDate.of(2026, 3, 2);
        when(getEmployeeWarningsUseCase.execute(new GetEmployeeWarningsQuery(EMPLOYEE_ID, MONTH))).thenReturn(List.of(
                new WorkTimeWarning(date, WorkTimeWarningType.MISSING_BREAK_TIME, 0.5d)));

        WorkTimeWarningDto[] response = given().accept(ContentType.JSON)
                .get("/worktime/warnings/" + MONTH)
                .then().statusCode(200).extract().as(WorkTimeWarningDto[].class);

        assertThat(response).singleElement().satisfies(warning -> {
            assertThat(warning.getType()).isEqualTo("MISSING_BREAK_TIME");
            assertThat(warning.getDate()).isEqualTo(date);
            assertThat(warning.getHours()).isEqualTo(0.5d);
        });
    }

    @Test
    void getEmployeeWarnings_shouldSendExplicitNullHoursForWarningWithoutQuantity() {
        allowRoles(Role.EMPLOYEE);
        when(getEmployeeWarningsUseCase.execute(new GetEmployeeWarningsQuery(EMPLOYEE_ID, MONTH))).thenReturn(List.of(
                new WorkTimeWarning(LocalDate.of(2026, 3, 2), WorkTimeWarningType.NO_TIME_ENTRY, null)));

        Map<String, Object> warning = firstWarningPayload();

        assertThat(warning)
                .containsOnlyKeys("type", "date", "hours")
                .containsEntry("type", "NO_TIME_ENTRY")
                .containsEntry("date", "2026-03-02")
                .containsEntry("hours", null);
    }

    @Test
    void getEmployeeWarnings_shouldReturnBookingConventionWarningWithTypeDateAndNullHours() {
        allowRoles(Role.EMPLOYEE);
        YearMonth october = YearMonth.of(2026, 10);
        LocalDate date = LocalDate.of(2026, 10, 5);
        when(getEmployeeWarningsUseCase.execute(new GetEmployeeWarningsQuery(EMPLOYEE_ID, october))).thenReturn(List.of(
                new WorkTimeWarning(date, WorkTimeWarningType.INTERNAL_NOTE_BILLABLE, null)));

        Map<String, Object> warning = given()
                .accept(ContentType.JSON)
                .get("/worktime/warnings/" + october)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("[0]");

        assertThat(warning)
                .containsOnlyKeys("type", "date", "hours")
                .containsEntry("type", "INTERNAL_NOTE_BILLABLE")
                .containsEntry("date", "2026-10-05")
                .containsEntry("hours", null);
    }

    @Test
    void getEmployeeWarnings_shouldReturnTravelAllowanceExceededWarningWithTypeDateAndHours() {
        allowRoles(Role.EMPLOYEE);
        YearMonth october = YearMonth.of(2026, 10);
        LocalDate date = LocalDate.of(2026, 10, 5);
        when(getEmployeeWarningsUseCase.execute(new GetEmployeeWarningsQuery(EMPLOYEE_ID, october))).thenReturn(List.of(
                new WorkTimeWarning(date, WorkTimeWarningType.TRAVEL_ALLOWANCE_EXCEEDED, 0.25d)));

        Map<String, Object> warning = given()
                .accept(ContentType.JSON)
                .get("/worktime/warnings/" + october)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("[0]");

        assertThat(warning)
                .containsOnlyKeys("type", "date", "hours")
                .containsEntry("type", "TRAVEL_ALLOWANCE_EXCEEDED")
                .containsEntry("date", "2026-10-05")
                .containsEntry("hours", 0.25f);
    }

    @Test
    void getEmployeeWarnings_shouldSendExplicitNullDateForMonthLevelWarning() {
        allowRoles(Role.EMPLOYEE);
        when(getEmployeeWarningsUseCase.execute(new GetEmployeeWarningsQuery(EMPLOYEE_ID, MONTH))).thenReturn(List.of(
                new WorkTimeWarning(null, WorkTimeWarningType.EMPTY_ENTRY_LIST, null)));

        Map<String, Object> warning = firstWarningPayload();

        assertThat(warning)
                .containsOnlyKeys("type", "date", "hours")
                .containsEntry("type", "EMPTY_ENTRY_LIST")
                .containsEntry("date", null)
                .containsEntry("hours", null);
    }

    @Test
    void getEmployeeWarnings_shouldRejectProjectLeadRole() {
        allowRoles(Role.PROJECT_LEAD);
        given().accept(ContentType.JSON).get("/worktime/warnings/" + MONTH).then().statusCode(403);
        verifyNoInteractions(getEmployeeWarningsUseCase);
    }

    @Test
    @TestSecurity
    void getEmployeeWarnings_shouldRejectUnauthenticatedRequest() {
        given().accept(ContentType.JSON).get("/worktime/warnings/" + MONTH).then().statusCode(401);
        verifyNoInteractions(getEmployeeWarningsUseCase);
    }

    @Test
    void getEmployeeWarnings_shouldRejectMalformedMonth() {
        allowRoles(Role.EMPLOYEE);
        given().accept(ContentType.JSON).get("/worktime/warnings/not-a-month").then().statusCode(400);
        verifyNoInteractions(getEmployeeWarningsUseCase);
    }

    @Test
    void getWorkTimeReport_shouldReturn422WhenEmployeeNotActive() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee " + EMPLOYEE_ID.value() + " is not active in 2020-01"))
                .when(getWorkTimeReportUseCase).execute(new GetWorkTimeReportQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE));

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/worktime/" + MONTH)
                .then()
                .statusCode(422)
                .body("code", equalTo("EMPLOYEE_NOT_ACTIVE"))
                .body("detail", equalTo("employee " + EMPLOYEE_ID.value() + " is not active in 2020-01"));
    }

    @Test
    void getWorkTimeReport_shouldReturn500WithoutCodeOrDetailWhenZepUsernameIsMissing() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new IllegalStateException("zep username missing for user: " + EMPLOYEE_ID.value()))
                .when(getWorkTimeReportUseCase).execute(new GetWorkTimeReportQuery(EMPLOYEE_ID, MONTH, Capacity.EMPLOYEE));

        given()
                .accept(ContentType.JSON)
                .queryParam("capacity", "EMPLOYEE")
                .get("/worktime/" + MONTH)
                .then()
                .statusCode(500)
                .body("code", nullValue())
                .body("detail", nullValue());
    }

    @Test
    void getEmployeeWarnings_shouldReturn422WhenEmployeeNotActive() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee " + EMPLOYEE_ID.value() + " is not active in 2020-01"))
                .when(getEmployeeWarningsUseCase).execute(new GetEmployeeWarningsQuery(EMPLOYEE_ID, MONTH));

        given().accept(ContentType.JSON).get("/worktime/warnings/" + MONTH)
                .then()
                .statusCode(422)
                .body("code", equalTo("EMPLOYEE_NOT_ACTIVE"));
    }

    @Test
    void getEmployeeAbsenceSummary_shouldReturnAllFieldsForEmployee() {
        allowRoles(Role.EMPLOYEE);
        when(getEmployeeAbsenceSummaryUseCase.execute(new GetEmployeeAbsenceSummaryQuery(EMPLOYEE_ID, MONTH))).thenReturn(new AbsenceSummary(
                5, 1, 2, 3, 4, 6, 7, 8, 9, 10, 11, Duration.ofMinutes(210), new BigDecimal("12.5")));

        Map<String, Object> body = given()
                .accept(ContentType.JSON)
                .get("/worktime/absence-summary/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("$");

        assertThat(body).containsOnly(
                Map.entry("vacationDays", 5),
                Map.entry("compensatoryDays", 1),
                Map.entry("nursingDays", 2),
                Map.entry("maternityLeaveDays", 3),
                Map.entry("externalTrainingDays", 4),
                Map.entry("conferenceDays", 6),
                Map.entry("maternityProtectionDays", 7),
                Map.entry("fatherMonthDays", 8),
                Map.entry("paidSpecialLeaveDays", 9),
                Map.entry("nonPaidVacationDays", 10),
                Map.entry("paidSickLeaveDays", 11),
                Map.entry("doctorsVisitHours", 3.5f),
                Map.entry("availableVacationDays", 12.5f));
    }

    @Test
    void getEmployeeAbsenceSummary_shouldReturnNullAvailableVacationDaysWhenUnknown() {
        allowRoles(Role.EMPLOYEE);
        when(getEmployeeAbsenceSummaryUseCase.execute(new GetEmployeeAbsenceSummaryQuery(EMPLOYEE_ID, MONTH))).thenReturn(new AbsenceSummary(
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, Duration.ZERO, null));

        Map<String, Object> body = given()
                .accept(ContentType.JSON)
                .get("/worktime/absence-summary/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("$");

        assertThat(body).containsEntry("availableVacationDays", null);
    }

    @Test
    void getEmployeeAbsenceSummary_shouldRejectMalformedMonth() {
        allowRoles(Role.EMPLOYEE);
        given().accept(ContentType.JSON).get("/worktime/absence-summary/not-a-month").then().statusCode(400);
        verifyNoInteractions(getEmployeeAbsenceSummaryUseCase);
    }

    @Test
    void getEmployeeAbsenceSummary_shouldRejectCallerWithoutEmployeeRole() {
        allowRoles(Role.PROJECT_LEAD);
        given().accept(ContentType.JSON).get("/worktime/absence-summary/" + MONTH).then().statusCode(403);
        verifyNoInteractions(getEmployeeAbsenceSummaryUseCase);
    }

    @Test
    void getEmployeeAbsenceSummary_shouldReturn422WhenEmployeeNotActive() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee " + EMPLOYEE_ID.value() + " is not active in 2020-01"))
                .when(getEmployeeAbsenceSummaryUseCase).execute(new GetEmployeeAbsenceSummaryQuery(EMPLOYEE_ID, MONTH));

        given().accept(ContentType.JSON).get("/worktime/absence-summary/" + MONTH).then().statusCode(422)
                .body("code", equalTo("EMPLOYEE_NOT_ACTIVE"));
    }

    @Test
    void getEmployeeOfficeDaySummary_shouldReturnSummaryForEmployee() {
        allowRoles(Role.EMPLOYEE);
        when(getEmployeeOfficeDaySummaryUseCase.execute(new GetEmployeeOfficeDaySummaryQuery(EMPLOYEE_ID, MONTH))).thenReturn(new OfficeDaySummary(14, 2, 3));

        Map<String, Object> body = given()
                .accept(ContentType.JSON)
                .get("/worktime/office-day-summary/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("$");

        assertThat(body).containsOnly(
                Map.entry("officeDays", 14),
                Map.entry("homeOfficeDays", 2),
                Map.entry("fridaysAtTheOffice", 3));
    }

    @Test
    void getEmployeeOfficeDaySummary_shouldRejectMalformedMonth() {
        allowRoles(Role.EMPLOYEE);
        given().accept(ContentType.JSON).get("/worktime/office-day-summary/not-a-month").then().statusCode(400);
        verifyNoInteractions(getEmployeeOfficeDaySummaryUseCase);
    }

    @Test
    void getEmployeeOfficeDaySummary_shouldRejectCallerWithoutEmployeeRole() {
        allowRoles(Role.PROJECT_LEAD);
        given().accept(ContentType.JSON).get("/worktime/office-day-summary/" + MONTH).then().statusCode(403);
        verifyNoInteractions(getEmployeeOfficeDaySummaryUseCase);
    }

    @Test
    void getEmployeeOfficeDaySummary_shouldReturn422WhenEmployeeNotActive() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee " + EMPLOYEE_ID.value() + " is not active in 2020-01"))
                .when(getEmployeeOfficeDaySummaryUseCase).execute(new GetEmployeeOfficeDaySummaryQuery(EMPLOYEE_ID, MONTH));

        given().accept(ContentType.JSON).get("/worktime/office-day-summary/" + MONTH).then().statusCode(422)
                .body("code", equalTo("EMPLOYEE_NOT_ACTIVE"));
    }

    @Test
    void getEmployeeHoursSummary_shouldReturnSummaryForEmployee() {
        allowRoles(Role.EMPLOYEE);
        when(getEmployeeHoursSummaryUseCase.execute(new GetEmployeeHoursSummaryQuery(EMPLOYEE_ID, MONTH))).thenReturn(new HoursSummary(
                Duration.ofHours(146), Duration.ofHours(100), new BigDecimal("68.49"), Duration.ofMinutes(-450)));

        Map<String, Object> body = given()
                .accept(ContentType.JSON)
                .get("/worktime/hours-summary/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("$");

        assertThat(body).containsOnly(
                Map.entry("totalHours", 146.0f),
                Map.entry("billableHours", 100.0f),
                Map.entry("billablePercentage", 68.49f),
                Map.entry("overtimeHours", -7.5f));
    }

    @Test
    void getEmployeeHoursSummary_shouldReturnNullOvertimeWhenUnknown() {
        allowRoles(Role.EMPLOYEE);
        when(getEmployeeHoursSummaryUseCase.execute(new GetEmployeeHoursSummaryQuery(EMPLOYEE_ID, MONTH))).thenReturn(new HoursSummary(
                Duration.ofHours(4), Duration.ZERO, BigDecimal.ZERO, null));

        Map<String, Object> body = given()
                .accept(ContentType.JSON)
                .get("/worktime/hours-summary/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("$");

        assertThat(body).containsEntry("overtimeHours", null).containsEntry("totalHours", 4.0f);
    }

    @Test
    void getEmployeeHoursSummary_shouldRejectMalformedMonth() {
        allowRoles(Role.EMPLOYEE);
        given().accept(ContentType.JSON).get("/worktime/hours-summary/not-a-month").then().statusCode(400);
        verifyNoInteractions(getEmployeeHoursSummaryUseCase);
    }

    @Test
    void getEmployeeHoursSummary_shouldRejectCallerWithoutEmployeeRole() {
        allowRoles(Role.PROJECT_LEAD);
        given().accept(ContentType.JSON).get("/worktime/hours-summary/" + MONTH).then().statusCode(403);
        verifyNoInteractions(getEmployeeHoursSummaryUseCase);
    }

    @Test
    void getEmployeeHoursSummary_shouldReturn422WhenEmployeeNotActive() {
        allowRoles(Role.EMPLOYEE);
        YearMonth notCovered = YearMonth.of(2020, 1);
        doThrow(new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee " + EMPLOYEE_ID.value() + " is not active in 2020-01"))
                .when(getEmployeeHoursSummaryUseCase).execute(new GetEmployeeHoursSummaryQuery(EMPLOYEE_ID, notCovered));

        given().accept(ContentType.JSON).get("/worktime/hours-summary/" + notCovered).then().statusCode(422)
                .body("code", equalTo("EMPLOYEE_NOT_ACTIVE"));
    }

    private Map<String, Object> firstWarningPayload() {
        return given()
                .accept(ContentType.JSON)
                .get("/worktime/warnings/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("[0]");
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

    private UserRef employeeRef() {
        return new UserRef(EMPLOYEE_ID, FullName.of("Ada", "Lovelace"), ZepUsername.of("ada"));
    }

    private ProjectRef projectRef() {
        return new ProjectRef(PROJECT_ID, 77, "Spec First");
    }
}
