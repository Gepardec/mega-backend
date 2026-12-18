package com.gepardec.mega.notification.domain.mail;

import java.time.YearMonth;
import java.util.Objects;

/**
 * What every clarification mail tells about the clarification.
 *
 * @param subjectEmployeeName {@code null} for a project-level clarification
 * @param textIsHtml          {@code true} when the text is markup produced by ZEP, rendered as is; otherwise the text is
 *                            plain text entered by a person and gets escaped
 */
public record ClarificationMailContext(
        String projectName,
        YearMonth month,
        String creatorName,
        String subjectEmployeeName,
        String text,
        boolean textIsHtml
) {

    public ClarificationMailContext {
        Objects.requireNonNull(projectName, "projectName must not be null");
        Objects.requireNonNull(month, "month must not be null");
        Objects.requireNonNull(creatorName, "creatorName must not be null");
        Objects.requireNonNull(text, "text must not be null");
    }
}
