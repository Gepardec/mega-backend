package com.gepardec.mega.hexagon.shared.domain.error;

import java.util.Objects;

/**
 * A failure the caller can recognise by its {@link ErrorCode}. Thrown with the constant that names the
 * reason; a subclass exists only when the failure carries data or code catches exactly that failure.
 * The message is shown to API clients as the problem's {@code detail}, so it must not hold personal data.
 */
public class DomainException extends RuntimeException {

    private final ErrorCode errorCode;

    public DomainException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public DomainException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode must not be null");
    }

    public ErrorCode errorCode() {
        return errorCode;
    }
}
