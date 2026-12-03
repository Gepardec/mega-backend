package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetEmployeeAbsencesUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeAbsenceZepPort;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;
import java.util.List;

@ApplicationScoped
@Transactional
public class GetEmployeeAbsencesService implements GetEmployeeAbsencesUseCase {

    private final UserRepository userRepository;
    private final WorkTimeAbsenceZepPort workTimeAbsenceZepPort;

    @Inject
    public GetEmployeeAbsencesService(
            UserRepository userRepository,
            WorkTimeAbsenceZepPort workTimeAbsenceZepPort
    ) {
        this.userRepository = userRepository;
        this.workTimeAbsenceZepPort = workTimeAbsenceZepPort;
    }

    @Override
    public List<Absence> getAbsences(UserId employeeId, YearMonth month) {
        User employee = ActiveEmployeeResolver.resolve(userRepository, employeeId, month);

        return workTimeAbsenceZepPort.fetchAbsencesForEmployee(employee.zepUsername(), month);
    }
}
