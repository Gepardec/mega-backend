package com.gepardec.mega.hexagon.worktime.domain.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Objects;

/**
 * Booked time of an employee in a payroll month and the overtime against the target derived from regular working
 * times and approved absences.
 *
 * @param billablePercentage billable time as a percentage of the total time, rounded to two decimals
 * @param overtime           worked time minus target time up to the evaluation day, possibly negative;
 *                           {@code null} when no regular working time is known
 */
public record HoursSummary(
        Duration totalTime,
        Duration billableTime,
        BigDecimal billablePercentage,
        Duration overtime
) {

    public HoursSummary {
        Objects.requireNonNull(totalTime, "totalTime must not be null");
        Objects.requireNonNull(billableTime, "billableTime must not be null");
        Objects.requireNonNull(billablePercentage, "billablePercentage must not be null");
    }
}
