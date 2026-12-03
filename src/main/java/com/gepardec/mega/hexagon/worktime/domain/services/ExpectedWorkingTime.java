package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;
import com.gepardec.mega.hexagon.user.domain.model.User;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Derives the days and hours an employee is expected to work in a month from the office calendar, the employment
 * periods and the regular working time valid on each day.
 */
@ApplicationScoped
public class ExpectedWorkingTime {

    /**
     * @return the working days of the month on which the employee is employed and, per the regular working time
     * valid on that day, works more than zero hours; days without a known regular working time count as working days
     */
    public Set<LocalDate> expectedWorkingDays(User employee, RegularWorkingTimes regularWorkingTimes, YearMonth month) {
        Objects.requireNonNull(employee, "employee must not be null");
        Objects.requireNonNull(regularWorkingTimes, "regularWorkingTimes must not be null");
        Objects.requireNonNull(month, "month must not be null");

        if (!employee.isActiveIn(month)) {
            return Set.of();
        }
        return OfficeCalendarUtil.getWorkingDaysForYearMonth(month).stream()
                .filter(employee::isActiveOn)
                .filter(date -> regularWorkingTimes.active(date)
                        .map(regularWorkingTime -> !regularWorkingTime.workingHours()
                                .getOrDefault(date.getDayOfWeek(), Duration.ZERO).isZero())
                        .orElse(true))
                .collect(Collectors.toUnmodifiableSet());
    }

    /**
     * Regular working hours per expected working day of the month, taken from the regular working time valid on
     * that day. Days without regular hours (weekends, holidays, non-working weekdays, days outside the employment)
     * are not contained.
     *
     * @return the hours per day, or empty when no regular working time is known for the month
     */
    public Optional<Map<LocalDate, Duration>> expectedWorkingHours(User employee, RegularWorkingTimes regularWorkingTimes, YearMonth month) {
        Objects.requireNonNull(employee, "employee must not be null");
        Objects.requireNonNull(regularWorkingTimes, "regularWorkingTimes must not be null");
        Objects.requireNonNull(month, "month must not be null");

        if (regularWorkingTimes.active(month).isEmpty()) {
            return Optional.empty();
        }
        Map<LocalDate, Duration> hoursPerDay = new HashMap<>();
        OfficeCalendarUtil.getWorkingDaysForYearMonth(month).stream()
                .filter(employee::isActiveOn)
                .forEach(date -> regularWorkingTimes.active(date)
                        .map(regularWorkingTime -> regularWorkingTime.workingHours()
                                .getOrDefault(date.getDayOfWeek(), Duration.ZERO))
                        .filter(duration -> !duration.isZero())
                        .ifPresent(duration -> hoursPerDay.put(date, duration)));
        return Optional.of(Map.copyOf(hoursPerDay));
    }
}
