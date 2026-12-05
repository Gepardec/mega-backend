package com.gepardec.mega.monthend.domain.model;

import com.gepardec.mega.shared.domain.model.ZepUsername;

import java.util.Optional;

public record ZepMailParseResult(
        Optional<ZepProjektzeitEntry> entry,
        Optional<ZepUsername> creatorUsername
) {
}
