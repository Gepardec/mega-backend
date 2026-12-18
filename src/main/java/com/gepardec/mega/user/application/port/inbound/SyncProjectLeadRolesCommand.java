package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserId;

import java.util.Objects;
import java.util.Set;

public record SyncProjectLeadRolesCommand(Set<UserId> leadUserIds) {

    public SyncProjectLeadRolesCommand {
        Objects.requireNonNull(leadUserIds, "leadUserIds must not be null");
    }
}
