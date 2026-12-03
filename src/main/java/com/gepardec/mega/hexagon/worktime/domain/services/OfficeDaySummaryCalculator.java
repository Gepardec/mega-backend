package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Derives office, home-office and Friday-in-office counts from the expected working days and approved absences.
 */
public final class OfficeDaySummaryCalculator {

    private OfficeDaySummaryCalculator() {
    }

    public static OfficeDaySummary calculate(Absences absences, Set<LocalDate> expectedWorkingDays) {
        Objects.requireNonNull(absences, "absences must not be null");
        Objects.requireNonNull(expectedWorkingDays, "expectedWorkingDays must not be null");

        Absences relevant = absences.approved().on(expectedWorkingDays);
        Set<LocalDate> absentDays = relevant.dates();
        Set<LocalDate> homeOfficeDays = relevant.ofType(AbsenceType.HOME_OFFICE).dates();
        Set<LocalDate> officeDays = expectedWorkingDays.stream()
                .filter(date -> !absentDays.contains(date))
                .collect(Collectors.toSet());

        return new OfficeDaySummary(
                officeDays.size(),
                homeOfficeDays.size(),
                (int) officeDays.stream().filter(date -> date.getDayOfWeek() == DayOfWeek.FRIDAY).count()
        );
    }
}
