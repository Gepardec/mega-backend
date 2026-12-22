package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.user.domain.model.User;

import java.util.Optional;

public interface GetUserUseCase {

    Optional<User> execute(GetUserQuery query);
}
