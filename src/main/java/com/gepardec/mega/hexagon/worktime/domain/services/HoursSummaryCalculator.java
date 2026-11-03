package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.HoursSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Sums booked and billable time of a payroll month and derives the overtime up to the evaluation day.
 * <p>
 * The target time is the sum of the expected working hours of every day up to the evaluation day; days covered by an
 * approved, target-reducing absence contribute nothing. Without expected working hours the overtime is unknown
 * ({@code null}); without an evaluation day (future month) both sides are zero.
 */
public final class HoursSummaryCalculator {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private HoursSummaryCalculator() {
    }

    /**
     * @param expectedWorkingHours regular working hours per expected working day, or {@code null} when unknown
     * @param evaluationDay        the last day counted for overtime, or {@code null} for a future month
     */
    public static HoursSummary calculate(
            Collection<? extends WorkTimeBooking> bookings,
            Collection<Absence> absences,
            Map<LocalDate, Duration> expectedWorkingHours,
            LocalDate evaluationDay
    ) {
        Objects.requireNonNull(bookings, "bookings must not be null");
        Objects.requireNonNull(absences, "absences must not be null");

        Duration totalTime = sum(bookings, booking -> true);
        Duration billableTime = sum(bookings, WorkTimeBooking::billable);

        return new HoursSummary(
                totalTime,
                billableTime,
                billablePercentage(totalTime, billableTime),
                overtime(bookings, absences, expectedWorkingHours, evaluationDay)
        );
    }

    private static BigDecimal billablePercentage(Duration totalTime, Duration billableTime) {
        if (totalTime.isZero()) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(billableTime.toMinutes())
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(totalTime.toMinutes()), 2, RoundingMode.HALF_UP);
    }

    private static Duration overtime(
            Collection<? extends WorkTimeBooking> bookings,
            Collection<Absence> absences,
            Map<LocalDate, Duration> expectedWorkingHours,
            LocalDate evaluationDay
    ) {
        if (expectedWorkingHours == null) {
            return null;
        }
        if (evaluationDay == null) {
            return Duration.ZERO;
        }

        Duration workedTime = sum(bookings, booking -> !booking.date().isAfter(evaluationDay));
        Set<LocalDate> targetFreeDays = absences.stream()
                .filter(Absence::approved)
                .filter(absence -> absence.type().reducesTargetHours())
                .map(Absence::date)
                .collect(Collectors.toSet());
        Duration targetTime = expectedWorkingHours.entrySet().stream()
                .filter(entry -> !entry.getKey().isAfter(evaluationDay))
                .filter(entry -> !targetFreeDays.contains(entry.getKey()))
                .map(Map.Entry::getValue)
                .reduce(Duration.ZERO, Duration::plus);
        return workedTime.minus(targetTime);
    }

    private static Duration sum(Collection<? extends WorkTimeBooking> bookings, Predicate<WorkTimeBooking> filter) {
        return bookings.stream()
                .filter(filter)
                .map(booking -> Duration.between(booking.from(), booking.to()))
                .reduce(Duration.ZERO, Duration::plus);
    }
}
