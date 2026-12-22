package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.user.domain.model.User;

import java.util.List;

public interface GetUsersActiveInMonthUseCase {

    List<User> execute(GetUsersActiveInMonthQuery query);
}
