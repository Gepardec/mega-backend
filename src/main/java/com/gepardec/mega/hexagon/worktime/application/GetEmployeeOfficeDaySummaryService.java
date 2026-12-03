package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeOfficeDaySummaryUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeRegularWorkingTimesZepPort;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;
import com.gepardec.mega.hexagon.worktime.domain.services.ExpectedWorkingTime;
import com.gepardec.mega.hexagon.worktime.domain.services.OfficeDaySummaryCalculator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;

@ApplicationScoped
@Transactional
public class GetEmployeeOfficeDaySummaryService implements GetEmployeeOfficeDaySummaryUseCase {

    private final UserRepository userRepository;
    private final WorkTimeAbsenceZepPort absencePort;
    private final WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort;
    private final ExpectedWorkingTime expectedWorkingTime;

    @Inject
    public GetEmployeeOfficeDaySummaryService(
            UserRepository userRepository,
            WorkTimeAbsenceZepPort absencePort,
            WorkTimeRegularWorkingTimesZepPort regularWorkingTimesPort,
            ExpectedWorkingTime expectedWorkingTime
    ) {
        this.userRepository = userRepository;
        this.absencePort = absencePort;
        this.regularWorkingTimesPort = regularWorkingTimesPort;
        this.expectedWorkingTime = expectedWorkingTime;
    }

    @Override
    public OfficeDaySummary getOfficeDaySummary(UserId employeeId, YearMonth month) {
        User employee = ActiveEmployeeResolver.resolve(userRepository, employeeId, month);

        return OfficeDaySummaryCalculator.calculate(
                absencePort.fetchAbsencesForEmployee(employee.zepUsername(), month),
                expectedWorkingTime.expectedWorkingDays(employee, regularWorkingTimesPort.fetch(employee.zepUsername()), month)
        );
    }
}
