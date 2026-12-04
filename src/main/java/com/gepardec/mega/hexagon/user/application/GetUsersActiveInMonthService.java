package com.gepardec.mega.hexagon.user.application;

import com.gepardec.mega.hexagon.user.application.port.inbound.GetUsersActiveInMonthUseCase;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;
import java.util.List;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class GetUsersActiveInMonthService implements GetUsersActiveInMonthUseCase {

    private final UserRepository userRepository;

    @Inject
    public GetUsersActiveInMonthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public List<User> execute(YearMonth payrollMonth) {
        return userRepository.findActiveIn(payrollMonth).stream()
                .sorted(User.byDisplayNameThenId())
                .toList();
    }
}
