package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.hexagon.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.hexagon.shared.domain.model.Role;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.application.port.outbound.ZepRegularWorkingTimesPort;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WarningRuleSettingsPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepMealEntryPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepProjectTaskPort;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import com.gepardec.mega.hexagon.worktime.domain.model.JourneyBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.JourneyDirection;
import com.gepardec.mega.hexagon.worktime.domain.model.WarningRule;
import com.gepardec.mega.hexagon.worktime.domain.model.WarningRuleSetting;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.hexagon.worktime.domain.services.ExpectedWorkingTime;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestSecurity(user = "test")
class WarningRuleSettingsFlowTest {

    private static final RegularWorkingTimes REGULAR_WORKING_TIMES = new RegularWorkingTimes(List.of());
    private static final YearMonth MONTH = YearMonth.of(2023, 10);
    private static final UserId USER_ID = UserId.of(Instancio.create(UUID.class));
    private static final ZepUsername USERNAME = ZepUsername.of("ada");

    @InjectMock
    AuthenticatedActorContext authenticatedActorContext;
    @InjectMock
    UserRepository userRepository;
    @InjectMock
    ZepAttendancePort bookingPort;
    @InjectMock
    ZepAbsencePort absencePort;
    @InjectMock
    ZepRegularWorkingTimesPort regularWorkingTimesPort;
    @InjectMock
    ExpectedWorkingTime expectedWorkingTime;
    @InjectMock
    ProjectRepository projectRepository;
    @InjectMock
    ZepMealEntryPort mealEntryPort;
    @InjectMock
    ZepProjectTaskPort projectTaskPort;
    @Inject
    WarningRuleSettingsPort settingsPort;

    @BeforeEach
    void setUp() {
        QuarkusTransaction.requiringNew().run(() -> Arrays.stream(WarningRule.values())
                .forEach(rule -> settingsPort.save(new WarningRuleSetting(rule, true, null))));

        LocalDate date = MONTH.atDay(6);
        when(authenticatedActorContext.userId()).thenReturn(USER_ID);
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(Instancio.of(User.class)
                .set(field(User::id), USER_ID)
                .set(field(User::zepUsername), USERNAME)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)))
                .create()));
        when(bookingPort.fetchBookings(ZepUsername.of("ada"), MONTH)).thenReturn(new WorkTimeBookings(List.of(
                journey(date.atTime(8, 0), JourneyDirection.TO), journey(date.atTime(16, 0), JourneyDirection.BACK))));
        when(absencePort.fetchAbsencesForEmployee(USERNAME, MONTH)).thenReturn(new Absences(List.of()));
        when(regularWorkingTimesPort.fetch(USERNAME)).thenReturn(REGULAR_WORKING_TIMES);
        when(expectedWorkingTime.expectedWorkingDays(any(User.class), eq(REGULAR_WORKING_TIMES), eq(MONTH))).thenReturn(Set.of(date));
        when(projectRepository.findByZepId(anyInt())).thenReturn(Optional.empty());
        when(mealEntryPort.fetchMealEntryDates(any(), any())).thenReturn(Set.of());
        when(projectTaskPort.fetchTasks(anySet())).thenReturn(List.of());
    }

    @Test
    void disablingMealEntryRuleThroughAdminEndpointRemovesItsWarning() {
        when(authenticatedActorContext.roles()).thenReturn(Set.of(Role.EMPLOYEE, Role.ADMIN));

        given().accept(ContentType.JSON).get("/worktime/warnings/2023-10")
                .then().statusCode(200)
                .body("type", hasItem("MEAL_ENTRY_MISSING"));

        given().contentType(ContentType.JSON).body("{\"enabled\": false, \"activeFrom\": null}")
                .put("/worktime/warning-rules/MEAL_ENTRY")
                .then().statusCode(200);

        given().accept(ContentType.JSON).get("/worktime/warnings/2023-10")
                .then().statusCode(200)
                .body("type", not(hasItem("MEAL_ENTRY_MISSING")));
    }

    private static JourneyBooking journey(LocalDateTime from, JourneyDirection direction) {
        return Instancio.of(JourneyBooking.class)
                .set(field(JourneyBooking::from), from)
                .set(field(JourneyBooking::to), from.plusHours(1))
                .set(field(JourneyBooking::direction), direction)
                .create();
    }
}
