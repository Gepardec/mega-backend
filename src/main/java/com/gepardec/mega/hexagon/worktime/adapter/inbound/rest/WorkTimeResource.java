package com.gepardec.mega.hexagon.worktime.adapter.inbound.rest;

import com.gepardec.mega.hexagon.generated.api.WorkTimeApi;
import com.gepardec.mega.hexagon.generated.model.CapacityDto;
import com.gepardec.mega.hexagon.shared.adapter.inbound.rest.SharedRefRestMapper;
import com.gepardec.mega.hexagon.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.hexagon.shared.application.security.MegaRolesAllowed;
import com.gepardec.mega.hexagon.shared.domain.model.Capacity;
import com.gepardec.mega.hexagon.shared.domain.model.Role;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeAbsenceSummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeHoursSummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeOfficeDaySummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeWarningsUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetWorkTimeReportUseCase;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.HoursSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeReport;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeWarning;
import io.quarkus.security.Authenticated;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;

import java.util.List;

@RequestScoped
@Authenticated
public class WorkTimeResource implements WorkTimeApi {

    private final GetWorkTimeReportUseCase getWorkTimeReportUseCase;
    private final AuthenticatedActorContext authenticatedActorContext;
    private final WorkTimeRestTransportHelper workTimeRestTransportHelper;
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
            WorkTimeRestTransportHelper workTimeRestTransportHelper,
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
        this.workTimeRestTransportHelper = workTimeRestTransportHelper;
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
    public Response getWorkTimeReport(String payrollMonth, CapacityDto capacity) {
        Capacity domainCapacity = sharedRefRestMapper.toDomain(capacity);
        authenticatedActorContext.requireCapacity(domainCapacity);

        UserId actorId = authenticatedActorContext.userId();
        WorkTimeReport report = getWorkTimeReportUseCase.getWorkTime(
                actorId,
                workTimeRestTransportHelper.parsePayrollMonth(payrollMonth),
                domainCapacity
        );
        return Response.ok(workTimeRestMapper.toDto(report)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getEmployeeWarnings(String payrollMonth) {
        UserId actorId = authenticatedActorContext.userId();
        List<WorkTimeWarning> warnings = getEmployeeWarningsUseCase.getWarnings(
                actorId,
                workTimeRestTransportHelper.parsePayrollMonth(payrollMonth)
        );
        return Response.ok(workTimeWarningRestMapper.toDto(warnings)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getEmployeeAbsenceSummary(String payrollMonth) {
        AbsenceSummary summary = getEmployeeAbsenceSummaryUseCase.getAbsenceSummary(
                authenticatedActorContext.userId(),
                workTimeRestTransportHelper.parsePayrollMonth(payrollMonth)
        );
        return Response.ok(workTimeSummaryRestMapper.toDto(summary)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getEmployeeOfficeDaySummary(String payrollMonth) {
        OfficeDaySummary summary = getEmployeeOfficeDaySummaryUseCase.getOfficeDaySummary(
                authenticatedActorContext.userId(),
                workTimeRestTransportHelper.parsePayrollMonth(payrollMonth)
        );
        return Response.ok(workTimeSummaryRestMapper.toDto(summary)).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getEmployeeHoursSummary(String payrollMonth) {
        HoursSummary summary = getEmployeeHoursSummaryUseCase.getHoursSummary(
                authenticatedActorContext.userId(),
                workTimeRestTransportHelper.parsePayrollMonth(payrollMonth)
        );
        return Response.ok(workTimeSummaryRestMapper.toDto(summary)).build();
    }
}
