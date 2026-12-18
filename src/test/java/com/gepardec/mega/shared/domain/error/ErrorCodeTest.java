package com.gepardec.mega.shared.domain.error;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

/**
 * Guards the API's error codes. The constant name is the code clients switch on, so renaming a constant
 * changes the API. {@link #codes_shouldMatchPublishedCatalogue()} pins every code with its category, which
 * decides the HTTP status: update it only when a code or status is intentionally changed.
 */
class ErrorCodeTest {

    @Test
    void codes_shouldBeUpperSnakeCase() {
        assertThat(ErrorCode.values())
                .allSatisfy(code -> assertThat(code.name()).matches("[A-Z][A-Z0-9]*(_[A-Z0-9]+)*"));
    }

    @Test
    void codes_shouldMatchPublishedCatalogue() {
        Map<String, ErrorCategory> actual = Arrays.stream(ErrorCode.values())
                .collect(Collectors.toMap(ErrorCode::name, ErrorCode::category));

        assertThat(actual).containsOnly(
                entry("FORBIDDEN", ErrorCategory.FORBIDDEN),
                entry("TASK_NOT_FOUND", ErrorCategory.NOT_FOUND),
                entry("CLARIFICATION_NOT_FOUND", ErrorCategory.NOT_FOUND),
                entry("CLARIFICATION_CLOSED", ErrorCategory.CONFLICT),
                entry("CLARIFICATION_NOT_RESOLVABLE", ErrorCategory.CONFLICT),
                entry("PROJECT_NOT_ACTIVE", ErrorCategory.UNPROCESSABLE),
                entry("EMPLOYEE_NOT_ASSIGNED_TO_PROJECT", ErrorCategory.UNPROCESSABLE),
                entry("NO_ELIGIBLE_PROJECT_LEAD", ErrorCategory.UNPROCESSABLE),
                entry("TASK_TYPE_NOT_BULK_COMPLETABLE", ErrorCategory.UNPROCESSABLE),
                entry("PROJECT_NOT_FOUND", ErrorCategory.NOT_FOUND),
                entry("LEISTUNGSNACHWEIS_NOT_APPLICABLE", ErrorCategory.CONFLICT),
                entry("INTERNAL_RATES_UNKNOWN_USERS", ErrorCategory.UNPROCESSABLE),
                entry("INTERNAL_RATES_EMPTY_FILE", ErrorCategory.INVALID),
                entry("INTERNAL_RATES_BAD_FORMAT", ErrorCategory.INVALID),
                entry("EMPLOYEE_NOT_ACTIVE", ErrorCategory.UNPROCESSABLE)
        );
    }
}
