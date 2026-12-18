package com.gepardec.mega.worktime.application;

import com.gepardec.mega.user.application.port.outbound.ZepRegularWorkingTimesPort;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeOfficeDaySummaryQuery;
import com.gepardec.mega.worktime.application.port.inbound.GetEmployeeOfficeDaySummaryUseCase;
import com.gepardec.mega.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.worktime.domain.model.OfficeDaySummary;
import com.gepardec.mega.worktime.domain.services.ExpectedWorkingTime;
import com.gepardec.mega.worktime.domain.services.OfficeDaySummaryCalculator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
@Transactional
public class GetEmployeeOfficeDaySummaryService implements GetEmployeeOfficeDaySummaryUseCase {

    private final UserRepository userRepository;
    private final ZepAbsencePort absencePort;
    private final ZepRegularWorkingTimesPort regularWorkingTimesPort;
    private final ExpectedWorkingTime expectedWorkingTime;

    @Inject
    public GetEmployeeOfficeDaySummaryService(
            UserRepository userRepository,
            ZepAbsencePort absencePort,
            ZepRegularWorkingTimesPort regularWorkingTimesPort,
            ExpectedWorkingTime expectedWorkingTime
    ) {
        this.userRepository = userRepository;
        this.absencePort = absencePort;
        this.regularWorkingTimesPort = regularWorkingTimesPort;
        this.expectedWorkingTime = expectedWorkingTime;
    }

    @Override
    public OfficeDaySummary execute(GetEmployeeOfficeDaySummaryQuery query) {
        User employee = ActiveEmployeeResolver.resolve(userRepository, query.employeeId(), query.month());

        return OfficeDaySummaryCalculator.calculate(
                absencePort.fetchAbsencesForEmployee(employee.zepUsername(), query.month()),
                expectedWorkingTime.expectedWorkingDays(employee, regularWorkingTimesPort.fetch(employee.zepUsername()), query.month())
        );
    }
}
