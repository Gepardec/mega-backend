package com.gepardec.mega.user.application;

import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.user.application.port.inbound.GetUserReferencesUseCase;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;
import java.util.List;
import java.util.Set;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class GetUserReferencesService implements GetUserReferencesUseCase {

    private final UserRepository userRepository;

    @Inject
    public GetUserReferencesService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public List<UserRef> execute(Set<UserId> userIds, YearMonth month) {
        if (userIds.isEmpty()) {
            return List.of();
        }
        return userRepository.findByIds(userIds).stream()
                .filter(user -> user.isSystemActor() || user.isActiveIn(month))
                .map(User::toRef)
                .toList();
    }
}
