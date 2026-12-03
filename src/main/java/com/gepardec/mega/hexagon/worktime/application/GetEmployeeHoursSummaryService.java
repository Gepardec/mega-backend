package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeHoursSummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeBookingZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeRegularWorkingTimesZepPort;
import com.gepardec.mega.hexagon.worktime.domain.model.HoursSummary;
import com.gepardec.mega.hexagon.worktime.domain.services.ExpectedWorkingTime;
import com.gepardec.mega.hexagon.worktime.domain.services.HoursSummaryCalculator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;
import java.time.YearMonth;

@ApplicationScoped
@Transactional
public class GetEmployeeHoursSummaryService implements GetEmployeeHoursSummaryUseCase {

    private final UserRepository userRepository;
    private final WorkTimeBookingZepPort bookingPort;
    private final WorkTimeAbsenceZepPort absencePort;
    private final WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort;
    private final ExpectedWorkingTime expectedWorkingTime;
    private final Clock clock;

    @Inject
    public GetEmployeeHoursSummaryService(
            UserRepository userRepository,
            WorkTimeBookingZepPort bookingPort,
            WorkTimeAbsenceZepPort absencePort,
            WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort,
            ExpectedWorkingTime expectedWorkingTime,
            Clock clock
    ) {
        this.userRepository = userRepository;
        this.bookingPort = bookingPort;
        this.absencePort = absencePort;
        this.regularWorkingTimesPort = regularWorkingTimesPort;
        this.expectedWorkingTime = expectedWorkingTime;
        this.clock = clock;
    }

    @Override
    public HoursSummary getHoursSummary(UserId employeeId, YearMonth month) {
        User employee = ActiveEmployeeResolver.resolve(userRepository, employeeId, month);

        return HoursSummaryCalculator.calculate(
                bookingPort.fetchBookingsForEmployee(employee.zepUsername().value(), month),
                absencePort.fetchAbsencesForEmployee(employee.zepUsername(), month),
                expectedWorkingTime.expectedWorkingHours(employee, regularWorkingTimesPort.fetch(employee.zepUsername()), month).orElse(null),
                PayrollMonthEvaluationDay.of(month, clock).orElse(null)
        );
    }
}
