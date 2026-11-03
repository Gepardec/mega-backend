package com.gepardec.mega.zep;

import com.gepardec.mega.domain.model.Employee;
import com.gepardec.mega.domain.model.Project;
import com.gepardec.mega.domain.model.ProjectTime;
import com.gepardec.mega.domain.model.monthlyreport.ProjectEntry;
import com.gepardec.mega.domain.model.monthlyreport.ProjectTimeEntry;
import com.gepardec.mega.zep.impl.Rest;
import com.gepardec.mega.zep.rest.dto.ZepAttendance;
import com.gepardec.mega.zep.rest.dto.ZepBillingType;
import com.gepardec.mega.zep.rest.dto.ZepCategory;
import com.gepardec.mega.zep.rest.dto.ZepEmployee;
import com.gepardec.mega.zep.rest.dto.ZepEmploymentPeriod;
import com.gepardec.mega.zep.rest.dto.ZepProject;
import com.gepardec.mega.zep.rest.dto.ZepProjectDetail;
import com.gepardec.mega.zep.rest.dto.ZepProjectEmployee;
import com.gepardec.mega.zep.rest.dto.ZepRegularWorkingTimes;
import com.gepardec.mega.zep.rest.mapper.ProjectEmployeesMapper;
import com.gepardec.mega.zep.rest.mapper.ProjectEntryMapper;
import com.gepardec.mega.zep.rest.mapper.ProjectMapper;
import com.gepardec.mega.zep.rest.service.AttendanceService;
import com.gepardec.mega.zep.rest.service.EmployeeService;
import com.gepardec.mega.zep.rest.service.EmploymentPeriodService;
import com.gepardec.mega.zep.rest.service.ProjectService;
import com.gepardec.mega.zep.rest.service.RegularWorkingTimesService;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.mockito.InjectSpy;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.MultivaluedHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@QuarkusTest
class ZepRestServiceImplTest {

    @InjectMock
    RegularWorkingTimesService regularWorkingTimesService;

    @Inject
    @Rest
    ZepService zepRestService;

    @InjectMock
    AttendanceService attendanceService;

    @InjectSpy
    ProjectMapper projectMapper;

    @InjectMock
    ProjectEmployeesMapper projectEmployeesMapper;

    @InjectMock
    ProjectService projectService;

    @InjectMock
    EmployeeService employeeService;

    @InjectMock
    EmploymentPeriodService employmentPeriodService;

    @InjectMock
    ProjectEntryMapper projectEntryMapper;

    @Test
    void getEmployee_whenNoEmployeeWithId_thenReturnNull() {
        when(employeeService.getZepEmployeeByUsername(anyString()))
                .thenReturn(Optional.empty());

        Employee actual = zepRestService.getEmployee("007-jbond");

        assertThat(actual).isNull();
    }

    @Test
    void getEmployee_whenEmployeeWithId_thenReturnEmployee() {
        ZepRegularWorkingTimes regularWorkingTimes = ZepRegularWorkingTimes.builder()
                .monday(8.0)
                .tuesday(8.0)
                .wednesday(8.0)
                .thursday(8.0)
                .friday(6.5)
                .saturday(0.0)
                .sunday(0.0)
                .startDate(LocalDateTime.of(2024, 2, 10, 0, 0, 0))
                .build();

        when(employeeService.getZepEmployeeByUsername(anyString()))
                .thenReturn(Optional.of(
                        ZepEmployee.builder()
                                .username("007-jbond")
                                .firstname("James")
                                .lastname("Bond")
                                .build()
                ));

        when(employmentPeriodService.getZepEmploymentPeriodsByUsername(anyString()))
                .thenReturn(createZepEmploymentPeriodList());

        when(regularWorkingTimesService.getRegularWorkingTimesByUsername(anyString()))
                .thenReturn(List.of(regularWorkingTimes));

        Employee actual = zepRestService.getEmployee("007-jbond");

        assertThat(actual).isNotNull();
    }

    @Test
    void getEmployees_whenEmployeesPresent_thenReturnEmployees() {
        when(employeeService.getZepEmployees())
                .thenReturn(
                        createZepEmployeesList()
                );

        when(employmentPeriodService.getZepEmploymentPeriodsByUsername(anyString()))
                .thenReturn(createZepEmploymentPeriodList());

        List<Employee> actual = zepRestService.getEmployees();

        assertThat(actual)
                .hasSize(2);
    }

    @Test
    void getProjectTimesForEmployeePerProject_whenProjectIsNotPresent_thenReturnListOf() {
        when(projectService.getProjectByName(anyString(), any(YearMonth.class)))
                .thenReturn(Optional.empty());

        List<ProjectTime> actual = zepRestService.getProjectTimesForEmployeePerProject("ABC", YearMonth.now());

        assertThat(actual)
                .isEmpty();
    }

    @Test
    void getProjectTimesForEmployeePerProject_whenProjectIsPresent_thenReturnProjectTimes() {
        when(projectService.getProjectByName(anyString(), any(YearMonth.class)))
                .thenReturn(Optional.of(
                        ZepProject.builder()
                                .id(1)
                                .name("ABC")
                                .build()
                ));

        when(projectService.getProjectEmployeesForId(anyInt(), any()))
                .thenReturn(createZepProjectEmployees());

        when(attendanceService.getAttendanceForUserProjectAndMonth(anyString(), any(YearMonth.class), anyInt()))
                .thenReturn(createAttendancesList());

        List<ProjectTime> actual = zepRestService.getProjectTimesForEmployeePerProject("ABC", YearMonth.of(2024, 6));

        assertThat(actual)
                .hasSize(6);
    }

    @ParameterizedTest
    @CsvSource({
            "007-jbond, 2024-06, true",
            "007-jbond, 2024-06, false"
    })
    void getProjectTimes_parametrized(String userId, YearMonth payrollMonth, boolean hasProjectTimes) {
        Employee employee = Employee.builder().userId(userId).build();

        if (hasProjectTimes) {
            List<ZepAttendance> zepAttendances = createAttendancesList();
            List<ProjectEntry> projectEntries = createProjectEntries();

            when(attendanceService.getAttendanceForUserAndMonth(userId, payrollMonth))
                    .thenReturn(zepAttendances);

            when(projectEntryMapper.mapList(zepAttendances))
                    .thenReturn(projectEntries);

            List<ProjectEntry> result = zepRestService.getProjectTimes(employee, payrollMonth);

            assertThat(result)
                    .containsExactlyElementsOf(projectEntries);
        } else {
            when(attendanceService.getAttendanceForUserAndMonth(userId, payrollMonth))
                    .thenReturn(Collections.emptyList());

            List<ProjectEntry> result = zepRestService.getProjectTimes(employee, payrollMonth);
            assertThat(result).isEmpty();
        }
    }

    @Test
    void getProjectByName_whenProjectIsPresent_thenReturnProject() {
        when(projectService.getProjectByName(anyString(), any(YearMonth.class)))
                .thenReturn(Optional.of(
                        ZepProject.builder()
                                .name("ABC")
                                .id(1)
                                .startDate(LocalDateTime.of(2024, 6, 12, 10, 0))
                                .build()
                ));

        when(projectMapper.map(any(ZepProject.class)))
                .thenReturn(Project.builder().projectId("ABC").startDate(LocalDate.of(2024, 6, 12)));

        Optional<Project> actual = zepRestService.getProjectByName("ABC", YearMonth.of(2024, 6));

        assertThat(actual).isPresent();
        assertThat(actual.get().getProjectId()).isEqualTo("ABC");
    }

    private List<ProjectEntry> createProjectEntries() {
        List<ProjectEntry> projectEntries = new ArrayList<>();

        projectEntries.add(
                ProjectTimeEntry.builder()
                        .fromTime(LocalDateTime.of(2024, 6, 3, 13, 20))
                        .toTime(LocalDateTime.of(2024, 6, 3, 16, 20))
                        .build()
        );

        projectEntries.add(
                ProjectTimeEntry.builder()
                        .fromTime(LocalDateTime.of(2024, 6, 4, 13, 20))
                        .toTime(LocalDateTime.of(2024, 6, 4, 16, 20))
                        .build()
        );

        projectEntries.add(
                ProjectTimeEntry.builder()
                        .fromTime(LocalDateTime.of(2024, 6, 5, 13, 20))
                        .toTime(LocalDateTime.of(2024, 6, 5, 16, 20))
                        .build()
        );

        return projectEntries;
    }

    private List<ZepAttendance> createAttendancesList() {
        List<ZepAttendance> attendanceList = new ArrayList<>();
        attendanceList.add(
                ZepAttendance.builder()
                        .id(1)
                        .duration(3.0)
                        .projectId(1)
                        .date(LocalDate.of(2024, 6, 3))
                        .from(LocalTime.of(13, 20))
                        .to(LocalTime.of(16, 30))
                        .build()
        );

        attendanceList.add(
                ZepAttendance.builder()
                        .id(2)
                        .duration(5.0)
                        .projectId(1)
                        .date(LocalDate.of(2024, 6, 4))
                        .from(LocalTime.of(13, 20))
                        .to(LocalTime.of(16, 30))
                        .build()
        );

        attendanceList.add(
                ZepAttendance.builder()
                        .id(3)
                        .duration(4.0)
                        .projectId(1)
                        .date(LocalDate.of(2024, 6, 5))
                        .from(LocalTime.of(13, 20))
                        .to(LocalTime.of(16, 30))
                        .build()
        );

        return attendanceList;
    }

    private List<ZepProjectEmployee> createZepProjectEmployees() {
        List<ZepProjectEmployee> projectEmployees = new ArrayList<>();
        projectEmployees.add(
                ZepProjectEmployee.builder()
                        .username("008-mmustermann")
                        .build()
        );

        projectEmployees.add(
                ZepProjectEmployee.builder()
                        .username("009-mmusterfrau")
                        .build()
        );

        return projectEmployees;
    }

    private List<ZepEmployee> createZepEmployeesList() {
        List<ZepEmployee> employees = new ArrayList<>();
        employees.add(
                ZepEmployee.builder()
                        .username("007-jbond")
                        .build()
        );

        employees.add(
                ZepEmployee.builder()
                        .username("008-mmustermann")
                        .build()
        );

        return employees;
    }

    private List<ZepEmploymentPeriod> createZepEmploymentPeriodList() {
        List<ZepEmploymentPeriod> employmentPeriods = new ArrayList<>();
        employmentPeriods.add(
                ZepEmploymentPeriod.builder()
                        .startDate(LocalDateTime.of(2024, 2, 10, 0, 0, 0))
                        .build()
        );
        return employmentPeriods;
    }

    @Nested
    class GetProjectsForMonthYear {

        private final ZepProject zepProject = ZepProject.builder().id(1).billingType(new ZepBillingType(1)).build();
        private final YearMonth payrollMonth = YearMonth.now();

        @BeforeEach
        void setUp() {
            when(projectService.getProjectsForMonthYear(payrollMonth))
                    .thenReturn(List.of(zepProject));
            when(projectService.getProjectById(1))
                    .thenReturn(Optional.of(createZepProjectDetail(zepProject)));
            when(projectEmployeesMapper.map(any())).thenReturn(new MultivaluedHashMap<>());
        }

        @Test
        void thenShouldMapCategoriesToProject() {
            assertThat(zepRestService.getProjectsForMonthYear(payrollMonth))
                    .hasSize(1)
                    .first()
                    .extracting(Project::getCategories)
                    .isEqualTo(List.of("INT"));
        }

        private ZepProjectDetail createZepProjectDetail(ZepProject zepProject) {
            return new ZepProjectDetail(zepProject, List.of(new ZepCategory("INT", Collections.emptyMap())));
        }
    }
}
