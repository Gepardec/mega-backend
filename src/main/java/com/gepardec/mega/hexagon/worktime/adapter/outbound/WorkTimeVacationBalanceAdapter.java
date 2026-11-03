package com.gepardec.mega.hexagon.worktime.adapter.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeVacationBalancePort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.math.BigDecimal;
import java.util.Optional;

@ApplicationScoped
public class WorkTimeVacationBalanceAdapter implements WorkTimeVacationBalancePort {

    private final UserRepository userRepository;
    private final PersonioEmployeePort personioEmployeePort;

    @Inject
    public WorkTimeVacationBalanceAdapter(UserRepository userRepository, PersonioEmployeePort personioEmployeePort) {
        this.userRepository = userRepository;
        this.personioEmployeePort = personioEmployeePort;
    }

    @Override
    public Optional<BigDecimal> availableVacationDays(UserId userId) {
        return userRepository.findById(userId)
                .map(User::personioId)
                .flatMap(personioEmployeePort::findAvailableVacationDays);
    }
}
