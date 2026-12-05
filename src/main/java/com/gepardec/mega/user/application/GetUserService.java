package com.gepardec.mega.user.application;

import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.user.application.port.inbound.GetUserUseCase;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.Optional;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class GetUserService implements GetUserUseCase {

    private final UserRepository userRepository;

    @Inject
    public GetUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public Optional<User> execute(UserId userId) {
        return userRepository.findById(userId);
    }
}
