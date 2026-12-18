package com.gepardec.mega.user.application.port.inbound;

public interface SyncProjectLeadRolesUseCase {

    SyncProjectLeadRolesResult execute(SyncProjectLeadRolesCommand command);
}
