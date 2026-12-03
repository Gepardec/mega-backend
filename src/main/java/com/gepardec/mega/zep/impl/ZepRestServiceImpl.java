package com.gepardec.mega.zep.impl;

import com.gepardec.mega.domain.model.Employee;
import com.gepardec.mega.domain.model.EmploymentPeriods;
import com.gepardec.mega.domain.model.Project;
import com.gepardec.mega.domain.model.ProjectTime;
import com.gepardec.mega.domain.model.RegularWorkingTimes;
import com.gepardec.mega.domain.model.monthlyreport.ProjectEntry;
import com.gepardec.mega.zep.ZepService;
import com.gepardec.mega.zep.rest.dto.ZepAttendance;
import com.gepardec.mega.zep.rest.dto.ZepCategory;
import com.gepardec.mega.zep.rest.dto.ZepEmployee;
import com.gepardec.mega.zep.rest.dto.ZepProject;
import com.gepardec.mega.zep.rest.dto.ZepProjectDetail;
import com.gepardec.mega.zep.rest.dto.ZepProjectEmployee;
import com.gepardec.mega.zep.rest.mapper.EmployeeMapper;
import com.gepardec.mega.zep.rest.mapper.EmploymentPeriodMapper;
import com.gepardec.mega.zep.rest.mapper.ProjectEmployeesMapper;
import com.gepardec.mega.zep.rest.mapper.ProjectEntryMapper;
import com.gepardec.mega.zep.rest.mapper.ProjectMapper;
import com.gepardec.mega.zep.rest.mapper.ProjectTimeMapper;
import com.gepardec.mega.zep.rest.mapper.RegularWorkingTimeMapper;
import com.gepardec.mega.zep.rest.service.AttendanceService;
import com.gepardec.mega.zep.rest.service.EmployeeService;
import com.gepardec.mega.zep.rest.service.EmploymentPeriodService;
import com.gepardec.mega.zep.rest.service.ProjectService;
import com.gepardec.mega.zep.rest.service.RegularWorkingTimesService;
import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.MultivaluedMap;
import org.apache.commons.lang3.NotImplementedException;
import org.slf4j.Logger;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;


@ApplicationScoped
@Rest
class ZepRestServiceImpl implements ZepService {

    @Inject
    EmployeeService zepEmployeeService;

    @Inject
    ProjectService projectService;

    @Inject
    AttendanceService attendanceService;

    @Inject
    RegularWorkingTimesService regularWorkingTimesService;

    @Inject
    EmploymentPeriodService employmentPeriodService;

    @Inject
    EmployeeMapper employeeMapper;

    @Inject
    ProjectEntryMapper projectEntryMapper;

    @Inject
    ProjectTimeMapper projectTimeMapper;

    @Inject
    ProjectMapper projectMapper;

    @Inject
    ProjectEmployeesMapper projectEmployeesMapper;

    @Inject
    EmploymentPeriodMapper employmentPeriodMapper;

    @Inject
    RegularWorkingTimeMapper regularWorkingTimeMapper;

    @Inject
    Logger logger;

    @Override
    public Employee getEmployee(String userId) {
        logger.debug("Retrieving employee {} from ZEP", userId);

        Optional<ZepEmployee> zepEmployee = zepEmployeeService.getZepEmployeeByUsername(userId);
        if (zepEmployee.isEmpty()) {
            logger.warn("No employee found for user {}", userId);
            return null;
        }

        var zepEmploymentPeriods = employmentPeriodService.getZepEmploymentPeriodsByUsername(userId);
        var zepRegularWorkingTimes = regularWorkingTimesService.getRegularWorkingTimesByUsername(userId);

        var employee = employeeMapper.map(zepEmployee.get());
        employee.setRegularWorkingTimes(new RegularWorkingTimes(regularWorkingTimeMapper.mapList(zepRegularWorkingTimes)));
        employee.setEmploymentPeriods(new EmploymentPeriods(employmentPeriodMapper.mapList(zepEmploymentPeriods)));
        return employee;
    }

    @Override
    public List<Employee> getEmployees() {
        logger.debug("Retrieving employees from ZEP");

        List<ZepEmployee> zepEmployees = zepEmployeeService.getZepEmployees();
        List<Employee> employees = employeeMapper.mapList(zepEmployees);
        employees.forEach(employee -> {
            // Regular working times are irrelevant when retrieving all employees, so we do not set them here
            var zepEmploymentPeriods = employmentPeriodService.getZepEmploymentPeriodsByUsername(employee.getUserId());
            employee.setEmploymentPeriods(new EmploymentPeriods(employmentPeriodMapper.mapList(zepEmploymentPeriods)));
        });

        return employees;
    }

    @Override
    public List<ProjectEntry> getProjectTimes(Employee employee, YearMonth payrollMonth) {
        logger.debug("Retrieving project times from ZEP of {}", employee.getUserId());
        return projectEntryMapper.mapList(
                attendanceService.getAttendanceForUserAndMonth(
                        employee.getUserId(),
                        payrollMonth
                )
        );
    }

    //TODO: This method name is misleading as it is not returning the project times for a specific employee but for all employees of a project
    //The misleading name is the result of the original method name in the ZepService interface being not well named
    @CacheResult(cacheName = "projectTimesForEmployeePerProject")
    @Override
    public List<ProjectTime> getProjectTimesForEmployeePerProject(String project, YearMonth payrollMonth) {
        List<ZepAttendance> allZepAttendancesForProject = new ArrayList<>();

        logger.debug("Retrieving project {} from ZEP", project);

        Optional<ZepProject> projectOpt = projectService.getProjectByName(project, payrollMonth);
        if (projectOpt.isEmpty()) {
            logger.warn("No project found for name {}", project);
            return List.of();
        }

        Integer projectId = projectOpt.get().id();

        logger.debug("Retrieving project employees of {} from ZEP", projectId);
        List<ZepProjectEmployee> projectEmployees = projectService.getProjectEmployeesForId(projectId, payrollMonth);

        projectEmployees.forEach(projectEmployee -> {
            logger.debug("Retrieving attendance of user {} of project {} from ZEP", projectEmployee.username(), projectId);
            allZepAttendancesForProject.addAll(attendanceService.getAttendanceForUserProjectAndMonth(projectEmployee.username(), payrollMonth, projectId));
        });
        return projectTimeMapper.mapList(allZepAttendancesForProject);
    }

    @Override
    public List<Project> getProjectsForMonthYear(YearMonth payrollMonth) {
        logger.debug("Retrieving projects for payroll month {} from ZEP", payrollMonth);
        List<ZepProject> zepProjects = projectService.getProjectsForMonthYear(payrollMonth);
        List<Project.Builder> projects = projectMapper.mapList(zepProjects);
        IntStream.range(0, projects.size())
                .forEach(i -> addProjectEmployeesToBuilder(projects.get(i), zepProjects.get(i), payrollMonth));
        return projects.stream()
                .map(Project.Builder::build)
                .toList();
    }

    @Override
    public Optional<Project> getProjectByName(String projectName, YearMonth payrollMonth) {
        logger.debug("Retrieving project {} from ZEP", projectName);
        Optional<ZepProject> zepProject = projectService.getProjectByName(projectName, payrollMonth);
        return zepProject.map(project -> projectMapper.map(project).build());
    }

    @Override
    public void updateEmployeeHourlyRate(String userId, Double newRate, String fromDate) {
        throw new NotImplementedException("This method is not provided in REST, use SOAP instead.");         // Currently not supported by REST - use SOAP instead
    }

    private void addProjectEmployeesToBuilder(Project.Builder projectBuilder, ZepProject zepProject, YearMonth payrollMonth) {
        List<ZepProjectEmployee> zepProjectEmployees = projectService.getProjectEmployeesForId(zepProject.id(), payrollMonth);
        MultivaluedMap<String, String> projectEmployeesMap = projectEmployeesMapper.map(zepProjectEmployees);
        Optional<ZepProjectDetail> projectDetails = projectService.getProjectById(zepProject.id());
        projectBuilder.employees(projectEmployeesMap.getOrDefault(ProjectEmployeesMapper.USER, new ArrayList<>()));
        projectBuilder.leads(projectEmployeesMap.getOrDefault(ProjectEmployeesMapper.LEAD, new ArrayList<>()));
        projectBuilder.categories(
                projectDetails.map(ZepProjectDetail::categories)
                        .stream()
                        .flatMap(List::stream)
                        .map(ZepCategory::name)
                        .toList()
        );
    }
}
