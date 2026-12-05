package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.util.Set;

public interface SyncProjectLeadRolesUseCase {

    SyncProjectLeadRolesResult execute(Set<UserId> leadUserIds);
}
