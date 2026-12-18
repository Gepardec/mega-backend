package com.gepardec.mega.user.application;

import com.gepardec.mega.user.application.port.inbound.GetUsersActiveInMonthQuery;
import com.gepardec.mega.user.application.port.inbound.GetUsersActiveInMonthUseCase;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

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
    public List<User> execute(GetUsersActiveInMonthQuery query) {
        return userRepository.findActiveIn(query.payrollMonth()).stream()
                .sorted(User.byDisplayNameThenId())
                .toList();
    }
}
