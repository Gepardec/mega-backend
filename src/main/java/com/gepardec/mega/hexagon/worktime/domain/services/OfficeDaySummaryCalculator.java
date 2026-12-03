package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Derives office, home-office and Friday-in-office counts from the expected working days and approved absences.
 */
public final class OfficeDaySummaryCalculator {

    private OfficeDaySummaryCalculator() {
    }

    public static OfficeDaySummary calculate(Collection<Absence> absences, Set<LocalDate> expectedWorkingDays) {
        Objects.requireNonNull(absences, "absences must not be null");
        Objects.requireNonNull(expectedWorkingDays, "expectedWorkingDays must not be null");

        Set<Absence> approvedOnWorkingDays = absences.stream()
                .filter(Absence::approved)
                .filter(absence -> expectedWorkingDays.contains(absence.date()))
                .collect(Collectors.toSet());
        Set<LocalDate> absentDays = approvedOnWorkingDays.stream()
                .map(Absence::date)
                .collect(Collectors.toSet());
        Set<LocalDate> homeOfficeDays = approvedOnWorkingDays.stream()
                .filter(absence -> absence.type() == AbsenceType.HOME_OFFICE)
                .map(Absence::date)
                .collect(Collectors.toSet());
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
