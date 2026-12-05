package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.user.domain.model.User;

import java.util.Optional;

public interface GetUserUseCase {

    Optional<User> execute(UserId userId);
}
