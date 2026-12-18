package com.gepardec.mega.worktime.application;

import com.gepardec.mega.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.worktime.application.port.inbound.GetWorkTimeReportQuery;
import com.gepardec.mega.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.worktime.domain.model.WorkTimeBooking;
import com.gepardec.mega.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.worktime.domain.model.WorkTimeReport;
import io.smallrye.mutiny.Uni;
import org.assertj.core.api.ThrowableAssert;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static com.gepardec.mega.worktime.domain.model.WorkTimeBookingFixtures.billable;
import static com.gepardec.mega.worktime.domain.model.WorkTimeBookingFixtures.nonBillable;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.instancio.Select.field;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetWorkTimeReportServiceTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 3);

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ZepProjectPort zepProjectPort;

    @Mock
    private ZepAttendancePort zepAttendancePort;

    private GetWorkTimeReportService service;

    @BeforeEach
    void setUp() {
        service = new GetWorkTimeReportService(
                projectRepository,
                userRepository,
                zepProjectPort,
                zepAttendancePort
        );
    }

    @Nested
    class EmployeeCapacity {

        @Test
        void getWorkTime_shouldAggregateHoursByProjectAndPreserveMonthTotal() {
            UserId employeeId = UserId.of(Instancio.create(UUID.class));
            ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
            ProjectId secondProjectId = ProjectId.of(Instancio.create(UUID.class));
            when(userRepository.findById(employeeId)).thenReturn(Optional.of(user(employeeId, "ada", "Ada Lovelace")));
            when(zepAttendancePort.fetchBookingsAsync(ZepUsername.of("ada"), MONTH)).thenReturn(Uni.createFrom().item(new WorkTimeBookings(List.of(
                    billable(11, 2.5d),
                    nonBillable(11, 1.5d),
                    billable(22, 3.0d)
            ))));
            when(projectRepository.findByZepId(11)).thenReturn(Optional.of(project(projectId, 11, "Alpha")));
            when(projectRepository.findByZepId(22)).thenReturn(Optional.of(project(secondProjectId, 22, "Beta")));

            WorkTimeReport report = service.execute(new GetWorkTimeReportQuery(employeeId, MONTH, Capacity.EMPLOYEE));

            assertThat(report.payrollMonth()).isEqualTo(MONTH);
            assertThat(report.entries()).extracting(entry -> entry.project().id())
                    .containsExactly(projectId, secondProjectId);
            assertThat(report.entries()).anySatisfy(entry -> {
                assertThat(entry.project().id()).isEqualTo(projectId);
                assertThat(entry.billableHours()).isEqualTo(2.5d);
                assertThat(entry.nonBillableHours()).isEqualTo(1.5d);
                assertThat(entry.employeeMonthTotalHours()).isEqualTo(7.0d);
            });
            assertThat(report.entries()).anySatisfy(entry -> {
                assertThat(entry.project().id()).isEqualTo(secondProjectId);
                assertThat(entry.billableHours()).isEqualTo(3.0d);
                assertThat(entry.nonBillableHours()).isZero();
                assertThat(entry.employeeMonthTotalHours()).isEqualTo(7.0d);
            });
        }

        @Test
        void getWorkTime_shouldSkipBookingsOnUnknownProjects() {
            UserId employeeId = UserId.of(Instancio.create(UUID.class));
            ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
            when(userRepository.findById(employeeId)).thenReturn(Optional.of(user(employeeId, "ada", "Ada Lovelace")));
            when(zepAttendancePort.fetchBookingsAsync(ZepUsername.of("ada"), MONTH)).thenReturn(Uni.createFrom().item(new WorkTimeBookings(List.of(
                    billable(11, 2.0d),
                    billable(99, 4.0d)
            ))));
            when(projectRepository.findByZepId(11)).thenReturn(Optional.of(project(projectId, 11, "Alpha")));
            when(projectRepository.findByZepId(99)).thenReturn(Optional.empty());

            WorkTimeReport report = service.execute(new GetWorkTimeReportQuery(employeeId, MONTH, Capacity.EMPLOYEE));

            assertThat(report.entries()).singleElement().satisfies(entry -> {
                assertThat(entry.project().id()).isEqualTo(projectId);
                assertThat(entry.employeeMonthTotalHours()).isEqualTo(6.0d);
            });
        }

        @Test
        void getWorkTime_shouldReturnEmptyReportWhenNoBookingsExist() {
            UserId employeeId = UserId.of(Instancio.create(UUID.class));
            when(userRepository.findById(employeeId)).thenReturn(Optional.of(user(employeeId, "ada", "Ada Lovelace")));
            when(zepAttendancePort.fetchBookingsAsync(ZepUsername.of("ada"), MONTH)).thenReturn(Uni.createFrom().item(new WorkTimeBookings(List.of())));

            WorkTimeReport report = service.execute(new GetWorkTimeReportQuery(employeeId, MONTH, Capacity.EMPLOYEE));

            assertThat(report.payrollMonth()).isEqualTo(MONTH);
            assertThat(report.entries()).isEmpty();
        }

        @Test
        void getWorkTime_shouldThrowEmployeeNotActiveWhenUserIsMissing() {
            UserId employeeId = UserId.of(Instancio.create(UUID.class));
            when(userRepository.findById(employeeId)).thenReturn(Optional.empty());

            ThrowableAssert.ThrowingCallable throwingCallable = () -> service.execute(new GetWorkTimeReportQuery(employeeId, MONTH, Capacity.EMPLOYEE));

            assertThatThrownBy(throwingCallable)
                    .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ACTIVE))
                    .hasMessage("employee %s is not active in %s".formatted(employeeId.value(), MONTH));
        }

        @Test
        void getWorkTime_shouldThrowIllegalStateExceptionWhenZepUsernameIsMissing() {
            UserId employeeId = UserId.of(Instancio.create(UUID.class));
            when(userRepository.findById(employeeId)).thenReturn(Optional.of(userWithoutZepUsername(employeeId)));

            ThrowableAssert.ThrowingCallable throwingCallable = () -> service.execute(new GetWorkTimeReportQuery(employeeId, MONTH, Capacity.EMPLOYEE));

            assertThatThrownBy(throwingCallable)
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessage("zep username missing for user: " + employeeId.value());
        }
    }

    @Nested
    class ControllingCapacity {

        @Test
        void getWorkTime_shouldAggregateEntriesAcrossAllLeadProjectsAndPreserveEmployeeTotals() {
            UserId projectLeadId = UserId.of(Instancio.create(UUID.class));
            UserId employeeId = UserId.of(Instancio.create(UUID.class));
            UserId secondEmployeeId = UserId.of(Instancio.create(UUID.class));
            Project alpha = project(ProjectId.of(Instancio.create(UUID.class)), 11, "Alpha");
            Project beta = project(ProjectId.of(Instancio.create(UUID.class)), 22, "Beta");
            when(projectRepository.findAllByLead(projectLeadId)).thenReturn(List.of(alpha, beta));
            when(zepProjectPort.fetchMemberUsernamesAsync(11, MONTH)).thenReturn(Uni.createFrom().item(Set.of(ZepUsername.of("ada"), ZepUsername.of("grace"))));
            when(zepProjectPort.fetchMemberUsernamesAsync(22, MONTH)).thenReturn(Uni.createFrom().item(Set.of(ZepUsername.of("ada"))));
            when(zepAttendancePort.fetchBookingsAsync(ZepUsername.of("ada"), MONTH)).thenReturn(Uni.createFrom().item(new WorkTimeBookings(List.of(
                    billable(11, 5.0d),
                    billable(22, 1.5d), nonBillable(22, 0.5d),
                    billable(33, 2.0d)
            ))));
            when(zepAttendancePort.fetchBookingsAsync(ZepUsername.of("grace"), MONTH)).thenReturn(Uni.createFrom().item(new WorkTimeBookings(List.of(
                    nonBillable(11, 3.5d)
            ))));
            when(userRepository.findByZepUsernames(Set.of(ZepUsername.of("ada"), ZepUsername.of("grace")))).thenReturn(List.of(
                    user(employeeId, "ada", "Ada Lovelace"),
                    user(secondEmployeeId, "grace", "Grace Hopper")
            ));

            WorkTimeReport report = service.execute(new GetWorkTimeReportQuery(projectLeadId, MONTH, Capacity.CONTROLLING));

            assertThat(report.payrollMonth()).isEqualTo(MONTH);
            // The booking on non-lead project 33 is filtered out, but still counts towards the employee total.
            assertThat(report.entries()).extracting(entry -> entry.employee().id(), entry -> entry.project().id())
                    .containsExactly(
                            tuple(employeeId, alpha.id()),
                            tuple(employeeId, beta.id()),
                            tuple(secondEmployeeId, alpha.id())
                    );
            assertThat(report.entries()).anySatisfy(entry -> {
                assertThat(entry.employee().id()).isEqualTo(employeeId);
                assertThat(entry.project().id()).isEqualTo(alpha.id());
                assertThat(entry.billableHours()).isEqualTo(5.0d);
                assertThat(entry.nonBillableHours()).isZero();
                assertThat(entry.employeeMonthTotalHours()).isEqualTo(9.0d);
            });
            assertThat(report.entries()).anySatisfy(entry -> {
                assertThat(entry.employee().id()).isEqualTo(employeeId);
                assertThat(entry.project().id()).isEqualTo(beta.id());
                assertThat(entry.billableHours()).isEqualTo(1.5d);
                assertThat(entry.nonBillableHours()).isEqualTo(0.5d);
                assertThat(entry.employeeMonthTotalHours()).isEqualTo(9.0d);
            });
            assertThat(report.entries()).anySatisfy(entry -> {
                assertThat(entry.employee().id()).isEqualTo(secondEmployeeId);
                assertThat(entry.project().id()).isEqualTo(alpha.id());
                assertThat(entry.billableHours()).isZero();
                assertThat(entry.nonBillableHours()).isEqualTo(3.5d);
                assertThat(entry.employeeMonthTotalHours()).isEqualTo(3.5d);
            });
            verify(zepProjectPort).fetchMemberUsernamesAsync(11, MONTH);
            verify(zepProjectPort).fetchMemberUsernamesAsync(22, MONTH);
        }

        @Test
        void getWorkTime_shouldReturnEmptyReportWhenCallerLeadsNoProjects() {
            UserId projectLeadId = UserId.of(Instancio.create(UUID.class));
            when(projectRepository.findAllByLead(projectLeadId)).thenReturn(List.of());

            WorkTimeReport report = service.execute(new GetWorkTimeReportQuery(projectLeadId, MONTH, Capacity.CONTROLLING));

            assertThat(report.payrollMonth()).isEqualTo(MONTH);
            assertThat(report.entries()).isEmpty();
        }

        @Test
        void getWorkTime_shouldReturnEmptyReportWhenNoEmployeesBookedTime() {
            UserId projectLeadId = UserId.of(Instancio.create(UUID.class));
            Project alpha = project(ProjectId.of(Instancio.create(UUID.class)), 11, "Alpha");
            when(projectRepository.findAllByLead(projectLeadId)).thenReturn(List.of(alpha));
            when(zepProjectPort.fetchMemberUsernamesAsync(11, MONTH)).thenReturn(Uni.createFrom().item(Set.of()));

            WorkTimeReport report = service.execute(new GetWorkTimeReportQuery(projectLeadId, MONTH, Capacity.CONTROLLING));

            assertThat(report.payrollMonth()).isEqualTo(MONTH);
            assertThat(report.entries()).isEmpty();
        }
    }

    @Test
    void getWorkTime_shouldReturnLeadEntryOnlyForLedProjectInControllingCapacityWithIdenticalHours() {
        UserId leadId = UserId.of(Instancio.create(UUID.class));
        User lead = user(leadId, "ada", "Ada Lovelace");
        Project led = project(ProjectId.of(Instancio.create(UUID.class)), 11, "Led");
        Project notLed = project(ProjectId.of(Instancio.create(UUID.class)), 22, "Not led");
        List<WorkTimeBooking> bookings = List.of(
                billable(11, 4.0d), nonBillable(11, 1.0d),
                billable(22, 2.0d)
        );
        when(userRepository.findById(leadId)).thenReturn(Optional.of(lead));
        when(projectRepository.findByZepId(11)).thenReturn(Optional.of(led));
        when(projectRepository.findByZepId(22)).thenReturn(Optional.of(notLed));
        when(projectRepository.findAllByLead(leadId)).thenReturn(List.of(led));
        when(zepProjectPort.fetchMemberUsernamesAsync(11, MONTH)).thenReturn(Uni.createFrom().item(Set.of(ZepUsername.of("ada"))));
        when(userRepository.findByZepUsernames(Set.of(ZepUsername.of("ada")))).thenReturn(List.of(lead));
        when(zepAttendancePort.fetchBookingsAsync(ZepUsername.of("ada"), MONTH)).thenReturn(Uni.createFrom().item(new WorkTimeBookings(bookings)));

        WorkTimeReport employeeReport = service.execute(new GetWorkTimeReportQuery(leadId, MONTH, Capacity.EMPLOYEE));
        WorkTimeReport controllingReport = service.execute(new GetWorkTimeReportQuery(leadId, MONTH, Capacity.CONTROLLING));

        assertThat(employeeReport.entries()).extracting(entry -> entry.project().id())
                .containsExactly(led.id(), notLed.id());
        assertThat(controllingReport.entries()).singleElement().satisfies(entry -> {
            assertThat(entry.project().id()).isEqualTo(led.id());
            assertThat(entry.billableHours()).isEqualTo(4.0d);
            assertThat(entry.nonBillableHours()).isOne();
            assertThat(entry.employeeMonthTotalHours()).isEqualTo(7.0d);
        });
        assertThat(employeeReport.entries()).filteredOn(entry -> entry.project().id().equals(led.id()))
                .singleElement()
                .isEqualTo(controllingReport.entries().getFirst());
    }

    private User user(UserId userId, String username, String fullName) {
        return activeUser(userId, toFullName(fullName), ZepUsername.of(username));
    }

    private Project project(ProjectId projectId, int zepId, String name) {
        return new Project(projectId, zepId, name, LocalDate.of(2020, 1, 1), null, false, false, Set.of());
    }

    private User userWithoutZepUsername(UserId userId) {
        return activeUser(userId, FullName.of("Ada", "Lovelace"), ZepUsername.of(""));
    }

    private User activeUser(UserId userId, FullName name, ZepUsername zepUsername) {
        return Instancio.of(User.class)
                .set(field(User::id), userId)
                .set(field(User::name), name)
                .set(field(User::zepUsername), zepUsername)
                .set(field(User::employmentPeriods), new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)))
                .create();
    }

    private FullName toFullName(String fullName) {
        String[] parts = fullName.split(" ", 2);
        return FullName.of(parts[0], parts.length > 1 ? parts[1] : null);
    }
}
