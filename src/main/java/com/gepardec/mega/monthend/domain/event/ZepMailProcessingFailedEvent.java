package com.gepardec.mega.monthend.domain.event;

import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.shared.domain.model.UserId;

public record ZepMailProcessingFailedEvent(
        UserId creatorUserId,
        Email creatorEmail,
        String originalRecipient,
        String errorMessage,
        String rawMailContent
) {
}
