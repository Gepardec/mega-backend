package com.gepardec.mega.shared.domain.error;

/**
 * A stable, transport-neutral identifier of a failure reason, shared by all topics. The constant name is the
 * code clients switch on, so renaming a constant changes the API. {@code ErrorCodeTest} pins every constant
 * with its category.
 * <p>
 * One constant per reason, without a topic prefix: a reason raised by several topics shares one constant.
 * Constants are grouped by topic with a comment per group.
 */
public enum ErrorCode {

    // shared
    FORBIDDEN(ErrorCategory.FORBIDDEN),

    // monthend
    TASK_NOT_FOUND(ErrorCategory.NOT_FOUND),
    CLARIFICATION_NOT_FOUND(ErrorCategory.NOT_FOUND),
    CLARIFICATION_CLOSED(ErrorCategory.CONFLICT),
    CLARIFICATION_NOT_RESOLVABLE(ErrorCategory.CONFLICT),
    PROJECT_NOT_ACTIVE(ErrorCategory.UNPROCESSABLE),
    EMPLOYEE_NOT_ASSIGNED_TO_PROJECT(ErrorCategory.UNPROCESSABLE),
    NO_ELIGIBLE_PROJECT_LEAD(ErrorCategory.UNPROCESSABLE),
    TASK_TYPE_NOT_BULK_COMPLETABLE(ErrorCategory.UNPROCESSABLE),

    // project
    PROJECT_NOT_FOUND(ErrorCategory.NOT_FOUND),
    LEISTUNGSNACHWEIS_NOT_APPLICABLE(ErrorCategory.CONFLICT),

    // user
    INTERNAL_RATES_UNKNOWN_USERS(ErrorCategory.UNPROCESSABLE),
    INTERNAL_RATES_EMPTY_FILE(ErrorCategory.INVALID),
    INTERNAL_RATES_BAD_FORMAT(ErrorCategory.INVALID),

    // shared by worktime, expense and monthend
    EMPLOYEE_NOT_ACTIVE(ErrorCategory.UNPROCESSABLE);

    private final ErrorCategory category;

    ErrorCode(ErrorCategory category) {
        this.category = category;
    }

    public ErrorCategory category() {
        return category;
    }
}
