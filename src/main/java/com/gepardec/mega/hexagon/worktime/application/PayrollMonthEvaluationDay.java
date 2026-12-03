package com.gepardec.mega.hexagon.worktime.application;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;

/**
 * Derives the day up to which a payroll month is evaluated: the last day for past months,
 * today for the current month, and none for future months.
 */
final class PayrollMonthEvaluationDay {

    private PayrollMonthEvaluationDay() {
    }

    static Optional<LocalDate> of(YearMonth payrollMonth, Clock clock) {
        Objects.requireNonNull(payrollMonth, "payrollMonth must not be null");
        Objects.requireNonNull(clock, "clock must not be null");

        LocalDate today = LocalDate.now(clock);
        YearMonth currentMonth = YearMonth.from(today);
        if (payrollMonth.isBefore(currentMonth)) {
            return Optional.of(payrollMonth.atEndOfMonth());
        }
        if (payrollMonth.equals(currentMonth)) {
            return Optional.of(today);
        }
        return Optional.empty();
    }
}
