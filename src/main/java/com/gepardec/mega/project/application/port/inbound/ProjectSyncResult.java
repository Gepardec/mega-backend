package com.gepardec.mega.project.application.port.inbound;

public record ProjectSyncResult(int created, int updated, int unchanged) {
}
