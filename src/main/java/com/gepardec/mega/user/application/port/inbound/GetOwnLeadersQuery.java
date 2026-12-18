package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.Email;

import java.util.Objects;

public record GetOwnLeadersQuery(Email email) {

    public GetOwnLeadersQuery {
        Objects.requireNonNull(email, "email must not be null");
    }
}
