package com.gepardec.mega.worktime.application;

import com.gepardec.mega.user.application.port.outbound.ZepRegularWorkingTimesPort;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeHoursSummaryQuery;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeHoursSummaryUseCase;
import com.gepardec.mega.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.worktime.domain.model.HoursSummary;
import com.gepardec.mega.worktime.domain.services.ExpectedWorkingTime;
import com.gepardec.mega.worktime.domain.services.HoursSummaryCalculator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Clock;

@ApplicationScoped
@Transactional
public class GetEmployeeHoursSummaryService implements GetEmployeeHoursSummaryUseCase {

    private final UserRepository userRepository;
    private final ZepAttendancePort bookingPort;
    private final ZepAbsencePort absencePort;
    private final ZepRegularWorkingTimesPort regularWorkingTimesPort;
    private final ExpectedWorkingTime expectedWorkingTime;
    private final Clock clock;

    @Inject
    public GetEmployeeHoursSummaryService(
            UserRepository userRepository,
            ZepAttendancePort bookingPort,
            ZepAbsencePort absencePort,
            ZepRegularWorkingTimesPort regularWorkingTimesPort,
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
    public HoursSummary execute(GetEmployeeHoursSummaryQuery query) {
        User employee = ActiveEmployeeResolver.resolve(userRepository, query.employeeId(), query.month());

        return HoursSummaryCalculator.calculate(
                bookingPort.fetchBookings(employee.zepUsername(), query.month()).values(),
                absencePort.fetchAbsencesForEmployee(employee.zepUsername(), query.month()),
                expectedWorkingTime.expectedWorkingHours(employee, regularWorkingTimesPort.fetch(employee.zepUsername()), query.month()).orElse(null),
                PayrollMonthEvaluationDay.of(query.month(), clock).orElse(null)
        );
    }
}
