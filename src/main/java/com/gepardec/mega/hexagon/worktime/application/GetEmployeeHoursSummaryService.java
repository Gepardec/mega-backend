package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeHoursSummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeBookingZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeExpectedWorkingDaysPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeUserSnapshotPort;
import com.gepardec.mega.hexagon.worktime.domain.model.HoursSummary;
import com.gepardec.mega.hexagon.worktime.domain.services.HoursSummaryCalculator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@ApplicationScoped
@Transactional
public class GetEmployeeHoursSummaryService implements GetEmployeeHoursSummaryUseCase {

    private final WorkTimeUserSnapshotPort userSnapshotPort;
    private final WorkTimeBookingZepPort bookingPort;
    private final WorkTimeAbsenceZepPort absencePort;
    private final WorkTimeExpectedWorkingDaysPort expectedWorkingDaysPort;
    private final Clock clock;

    @Inject
    public GetEmployeeHoursSummaryService(
            WorkTimeUserSnapshotPort userSnapshotPort,
            WorkTimeBookingZepPort bookingPort,
            WorkTimeAbsenceZepPort absencePort,
            WorkTimeExpectedWorkingDaysPort expectedWorkingDaysPort,
            Clock clock
    ) {
        this.userSnapshotPort = userSnapshotPort;
        this.bookingPort = bookingPort;
        this.absencePort = absencePort;
        this.expectedWorkingDaysPort = expectedWorkingDaysPort;
        this.clock = clock;
    }

    @Override
    public HoursSummary getHoursSummary(UserId employeeId, YearMonth month) {
        UserRef employee = ActiveEmployeeResolver.resolve(userSnapshotPort, employeeId, month);

        return HoursSummaryCalculator.calculate(
                bookingPort.fetchBookingsForEmployee(employee.zepUsername().value(), month),
                absencePort.fetchAbsencesForEmployee(employee.zepUsername(), month),
                expectedWorkingDaysPort.expectedWorkingHours(employeeId, month).orElse(null),
                PayrollMonthEvaluationDay.of(month, clock).orElse(null)
        );
    }
}
