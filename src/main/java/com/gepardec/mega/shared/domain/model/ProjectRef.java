package com.gepardec.mega.shared.domain.model;

import java.util.Objects;

public record ProjectRef(
        ProjectId id,
        int zepId,
        String name
) {

    public ProjectRef {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(name, "name must not be null");
    }
}
