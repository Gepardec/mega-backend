package com.gepardec.mega.notification.domain.mail;

import com.gepardec.mega.shared.domain.model.Email;

import java.util.Objects;

public record MailRecipient(Email email, String firstName) {

    public MailRecipient {
        Objects.requireNonNull(email, "email must not be null");
        Objects.requireNonNull(firstName, "firstName must not be null");
    }
}
