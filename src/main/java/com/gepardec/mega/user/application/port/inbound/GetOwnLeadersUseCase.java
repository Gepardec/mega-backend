package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.user.domain.model.Leaders;

public interface GetOwnLeadersUseCase {

    Leaders execute(GetOwnLeadersQuery query);
}
