package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeAbsenceSummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeBookingZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeExpectedWorkingDaysPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeUserSnapshotPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeVacationBalancePort;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.hexagon.worktime.domain.services.AbsenceSummaryCalculator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;

@ApplicationScoped
@Transactional
public class GetEmployeeAbsenceSummaryService implements GetEmployeeAbsenceSummaryUseCase {

    private final WorkTimeUserSnapshotPort userSnapshotPort;
    private final WorkTimeAbsenceZepPort absencePort;
    private final WorkTimeExpectedWorkingDaysPort expectedWorkingDaysPort;
    private final WorkTimeBookingZepPort bookingPort;
    private final WorkTimeVacationBalancePort vacationBalancePort;

    @Inject
    public GetEmployeeAbsenceSummaryService(
            WorkTimeUserSnapshotPort userSnapshotPort,
            WorkTimeAbsenceZepPort absencePort,
            WorkTimeExpectedWorkingDaysPort expectedWorkingDaysPort,
            WorkTimeBookingZepPort bookingPort,
            WorkTimeVacationBalancePort vacationBalancePort
    ) {
        this.userSnapshotPort = userSnapshotPort;
        this.absencePort = absencePort;
        this.expectedWorkingDaysPort = expectedWorkingDaysPort;
        this.bookingPort = bookingPort;
        this.vacationBalancePort = vacationBalancePort;
    }

    @Override
    public AbsenceSummary getAbsenceSummary(UserId employeeId, YearMonth month) {
        UserRef employee = ActiveEmployeeResolver.resolve(userSnapshotPort, employeeId, month);

        return AbsenceSummaryCalculator.calculate(
                absencePort.fetchAbsencesForEmployee(employee.zepUsername(), month),
                expectedWorkingDaysPort.expectedWorkingDays(employeeId, month),
                bookingPort.fetchBookingsForEmployee(employee.zepUsername().value(), month),
                vacationBalancePort.availableVacationDays(employeeId).orElse(null)
        );
    }
}
