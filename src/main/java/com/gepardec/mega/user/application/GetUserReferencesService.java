package com.gepardec.mega.user.application;

import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.user.application.port.inbound.GetUserReferencesQuery;
import com.gepardec.mega.user.application.port.inbound.GetUserReferencesUseCase;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class GetUserReferencesService implements GetUserReferencesUseCase {

    private final UserRepository userRepository;

    @Inject
    public GetUserReferencesService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public List<UserRef> execute(GetUserReferencesQuery query) {
        if (query.userIds().isEmpty()) {
            return List.of();
        }
        return userRepository.findByIds(query.userIds()).stream()
                .filter(user -> user.isSystemActor() || user.isActiveIn(query.month()))
                .map(User::toRef)
                .toList();
    }
}
