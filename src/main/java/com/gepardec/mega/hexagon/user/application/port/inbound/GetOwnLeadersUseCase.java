package com.gepardec.mega.hexagon.user.application.port.inbound;

import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.user.domain.model.Leaders;

public interface GetOwnLeadersUseCase {

    Leaders getLeaders(Email email);
}
