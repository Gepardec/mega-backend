package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeAbsenceSummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeBookingZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeRegularWorkingTimesZepPort;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.hexagon.worktime.domain.services.AbsenceSummaryCalculator;
import com.gepardec.mega.hexagon.worktime.domain.services.ExpectedWorkingTime;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Optional;

@ApplicationScoped
@Transactional
public class GetEmployeeAbsenceSummaryService implements GetEmployeeAbsenceSummaryUseCase {

    private final UserRepository userRepository;
    private final WorkTimeAbsenceZepPort absencePort;
    private final WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort;
    private final ExpectedWorkingTime expectedWorkingTime;
    private final WorkTimeBookingZepPort bookingPort;
    private final PersonioEmployeePort personioEmployeePort;

    @Inject
    public GetEmployeeAbsenceSummaryService(
            UserRepository userRepository,
            WorkTimeAbsenceZepPort absencePort,
            WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort,
            ExpectedWorkingTime expectedWorkingTime,
            WorkTimeBookingZepPort bookingPort,
            PersonioEmployeePort personioEmployeePort
    ) {
        this.userRepository = userRepository;
        this.absencePort = absencePort;
        this.regularWorkingTimesPort = regularWorkingTimesPort;
        this.expectedWorkingTime = expectedWorkingTime;
        this.bookingPort = bookingPort;
        this.personioEmployeePort = personioEmployeePort;
    }

    @Override
    public AbsenceSummary getAbsenceSummary(UserId employeeId, YearMonth month) {
        User employee = ActiveEmployeeResolver.resolve(userRepository, employeeId, month);

        return AbsenceSummaryCalculator.calculate(
                absencePort.fetchAbsencesForEmployee(employee.zepUsername(), month),
                expectedWorkingTime.expectedWorkingDays(employee, regularWorkingTimesPort.fetch(employee.zepUsername()), month),
                bookingPort.fetchBookingsForEmployee(employee.zepUsername().value(), month),
                availableVacationDays(employee).orElse(null)
        );
    }

    private Optional<BigDecimal> availableVacationDays(User employee) {
        if (!employee.hasPersonioId()) {
            return Optional.empty();
        }
        return personioEmployeePort.findAvailableVacationDays(employee.personioId());
    }
}
