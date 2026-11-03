package com.gepardec.mega.hexagon.worktime.domain.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

/**
 * Approved absence days per absence type (home office excluded) on the employee's expected working days of a
 * payroll month, the time booked as doctor's visits, and the available paid vacation days.
 *
 * @param availableVacationDays the available paid vacation days, or {@code null} when unknown
 */
public record AbsenceSummary(
        int vacationDays,
        int compensatoryDays,
        int nursingDays,
        int maternityLeaveDays,
        int externalTrainingDays,
        int conferenceDays,
        int maternityProtectionDays,
        int fatherMonthDays,
        int paidSpecialLeaveDays,
        int nonPaidVacationDays,
        int paidSickLeaveDays,
        Duration doctorsVisitTime,
        BigDecimal availableVacationDays
) {

    public AbsenceSummary {
        Objects.requireNonNull(doctorsVisitTime, "doctorsVisitTime must not be null");
    }
}
