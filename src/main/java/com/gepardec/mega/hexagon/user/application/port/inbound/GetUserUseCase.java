package com.gepardec.mega.hexagon.user.application.port.inbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.User;

import java.util.Optional;

public interface GetUserUseCase {

    Optional<User> findById(UserId userId);
}
