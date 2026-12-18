package com.gepardec.mega.worktime.adapter.inbound.rest;

import com.gepardec.mega.generated.api.WorkTimeApi;
import com.gepardec.mega.generated.model.CapacityDto;
import com.gepardec.mega.shared.adapter.inbound.rest.SharedRefRestMapper;
import com.gepardec.mega.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.shared.application.security.MegaRolesAllowed;
import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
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
import com.gepardec.mega.worktime.domain.model.WorkTimeReport;
import com.gepardec.mega.worktime.domain.model.WorkTimeWarning;
import io.quarkus.security.Authenticated;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;

import java.time.YearMonth;
import java.util.List;

@RequestScoped
@Authenticated
public class WorkTimeResource implements WorkTimeApi {

    private final GetWorkTimeReportUseCase getWorkTimeReportUseCase;
    private final AuthenticatedActorContext authenticatedActorContext;
    private final WorkTimeRestMapper workTimeRestMapper;
    private final GetEmployeeWarningsUseCase getEmployeeWarningsUseCase;
    private final WorkTimeWarningRestMapper workTimeWarningRestMapper;
    private final SharedRefRestMapper sharedRefRestMapper;
    private final GetEmployeeAbsenceSummaryUseCase getEmployeeAbsenceSummaryUseCase;
    private final GetEmployeeOfficeDaySummaryUseCase getEmployeeOfficeDaySummaryUseCase;
    private final GetEmployeeHoursSummaryUseCase getEmployeeHoursSummaryUseCase;
    private final WorkTimeSummaryRestMapper workTimeSummaryRestMapper;

    @Inject
    public WorkTimeResource(
            GetWorkTimeReportUseCase getWorkTimeReportUseCase,
            AuthenticatedActorContext authenticatedActorContext,
            WorkTimeRestMapper workTimeRestMapper,
            GetEmployeeWarningsUseCase getEmployeeWarningsUseCase,
            WorkTimeWarningRestMapper workTimeWarningRestMapper,
            SharedRefRestMapper sharedRefRestMapper,
            GetEmployeeAbsenceSummaryUseCase getEmployeeAbsenceSummaryUseCase,
            GetEmployeeOfficeDaySummaryUseCase getEmployeeOfficeDaySummaryUseCase,
            GetEmployeeHoursSummaryUseCase getEmployeeHoursSummaryUseCase,
            WorkTimeSummaryRestMapper workTimeSummaryRestMapper
    ) {
        this.getWorkTimeReportUseCase = getWorkTimeReportUseCase;
        this.authenticatedActorContext = authenticatedActorContext;
        this.workTimeRestMapper = workTimeRestMapper;
        this.getEmployeeWarningsUseCase = getEmployeeWarningsUseCase;
        this.workTimeWarningRestMapper = workTimeWarningRestMapper;
        this.sharedRefRestMapper = sharedRefRestMapper;
        this.getEmployeeAbsenceSummaryUseCase = getEmployeeAbsenceSummaryUseCase;
        this.getEmployeeOfficeDaySummaryUseCase = getEmployeeOfficeDaySummaryUseCase;
        this.getEmployeeHoursSummaryUseCase = getEmployeeHoursSummaryUseCase;
        this.workTimeSummaryRestMapper = workTimeSummaryRestMapper;
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getWorkTimeReport(YearMonth payrollMonth, CapacityDto capacity) {
        Capacity domainCapacity = sharedRefRestMapper.toDomain(capacity);
        authenticatedActorContext.requireCapacity(domainCapacity);

        UserId actorId = authenticatedActorContext.userId();
        WorkTimeReport report = getWorkTimeReportUseCase.execute(
                new GetWorkTimeReportQuery(
                        actorId,
                        payrollMonth,
                        domainCapacity
                )
        );
        return Response.ok(workTimeRestMapper.toDto(report)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getEmployeeWarnings(YearMonth payrollMonth) {
        UserId actorId = authenticatedActorContext.userId();
        List<WorkTimeWarning> warnings = getEmployeeWarningsUseCase.execute(
                new GetEmployeeWarningsQuery(
                        actorId,
                        payrollMonth
                )
        );
        return Response.ok(workTimeWarningRestMapper.toDto(warnings)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getEmployeeAbsenceSummary(YearMonth payrollMonth) {
        AbsenceSummary summary = getEmployeeAbsenceSummaryUseCase.execute(
                new GetEmployeeAbsenceSummaryQuery(
                        authenticatedActorContext.userId(),
                        payrollMonth
                )
        );
        return Response.ok(workTimeSummaryRestMapper.toDto(summary)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getEmployeeOfficeDaySummary(YearMonth payrollMonth) {
        OfficeDaySummary summary = getEmployeeOfficeDaySummaryUseCase.execute(
                new GetEmployeeOfficeDaySummaryQuery(
                        authenticatedActorContext.userId(),
                        payrollMonth
                )
        );
        return Response.ok(workTimeSummaryRestMapper.toDto(summary)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getEmployeeHoursSummary(YearMonth payrollMonth) {
        HoursSummary summary = getEmployeeHoursSummaryUseCase.execute(
                new GetEmployeeHoursSummaryQuery(
                        authenticatedActorContext.userId(),
                        payrollMonth
                )
        );
        return Response.ok(workTimeSummaryRestMapper.toDto(summary)).build();
    }
}
