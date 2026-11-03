package com.gepardec.mega.hexagon.expense.adapter.outbound;

import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseEmployeeSnapshotPort;
import com.gepardec.mega.hexagon.expense.domain.model.ExpenseEmployee;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.YearMonth;
import java.util.Optional;

@ApplicationScoped
public class ExpenseEmployeeSnapshotAdapter implements ExpenseEmployeeSnapshotPort {

    private final UserRepository userRepository;
    private final ExpenseEmployeeSnapshotMapper mapper;

    @Inject
    public ExpenseEmployeeSnapshotAdapter(UserRepository userRepository, ExpenseEmployeeSnapshotMapper mapper) {
        this.userRepository = userRepository;
        this.mapper = mapper;
    }

    @Override
    public Optional<ExpenseEmployee> findActiveById(UserId userId, YearMonth month) {
        return userRepository.findById(userId)
                .filter(user -> user.isActiveIn(month))
                .map(mapper::toSnapshot);
    }
}
