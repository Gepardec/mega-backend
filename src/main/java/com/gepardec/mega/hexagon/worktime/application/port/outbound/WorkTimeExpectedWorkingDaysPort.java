package com.gepardec.mega.hexagon.worktime.application.port.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;

import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface WorkTimeExpectedWorkingDaysPort {
    Set<LocalDate> expectedWorkingDays(UserId userId, YearMonth month);

    /**
     * Regular working hours per expected working day of the month, taken from the regular working time
     * valid on that day. Days without regular hours (weekends, holidays, non-working weekdays, days before
     * the employment start) are not contained.
     *
     * @return the hours per day, or empty when no regular working time is known for the month
     */
    Optional<Map<LocalDate, Duration>> expectedWorkingHours(UserId userId, YearMonth month);
}
