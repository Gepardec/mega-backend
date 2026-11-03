package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeOfficeDaySummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeExpectedWorkingDaysPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeUserSnapshotPort;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;
import com.gepardec.mega.hexagon.worktime.domain.services.OfficeDaySummaryCalculator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;

@ApplicationScoped
@Transactional
public class GetEmployeeOfficeDaySummaryService implements GetEmployeeOfficeDaySummaryUseCase {

    private final WorkTimeUserSnapshotPort userSnapshotPort;
    private final WorkTimeAbsenceZepPort absencePort;
    private final WorkTimeExpectedWorkingDaysPort expectedWorkingDaysPort;

    @Inject
    public GetEmployeeOfficeDaySummaryService(
            WorkTimeUserSnapshotPort userSnapshotPort,
            WorkTimeAbsenceZepPort absencePort,
            WorkTimeExpectedWorkingDaysPort expectedWorkingDaysPort
    ) {
        this.userSnapshotPort = userSnapshotPort;
        this.absencePort = absencePort;
        this.expectedWorkingDaysPort = expectedWorkingDaysPort;
    }

    @Override
    public OfficeDaySummary getOfficeDaySummary(UserId employeeId, YearMonth month) {
        UserRef employee = ActiveEmployeeResolver.resolve(userSnapshotPort, employeeId, month);

        return OfficeDaySummaryCalculator.calculate(
                absencePort.fetchAbsencesForEmployee(employee.zepUsername(), month),
                expectedWorkingDaysPort.expectedWorkingDays(employeeId, month)
        );
    }
}
