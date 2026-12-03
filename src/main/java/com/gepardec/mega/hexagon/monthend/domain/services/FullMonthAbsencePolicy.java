package com.gepardec.mega.hexagon.monthend.domain.services;

import com.gepardec.mega.hexagon.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Decides whether an employee was absent for an entire month. Home office and external training are not absences
 * for this decision; every other absence type is.
 */
public final class FullMonthAbsencePolicy {

    private static final Set<AbsenceType> NON_QUALIFYING_ABSENCE_TYPES =
            EnumSet.of(AbsenceType.HOME_OFFICE, AbsenceType.EXTERNAL_TRAINING);

    private FullMonthAbsencePolicy() {
    }

    public static Set<LocalDate> qualifyingAbsentDays(Collection<Absence> absences) {
        Objects.requireNonNull(absences, "absences must not be null");

        return absences.stream()
                .filter(absence -> !NON_QUALIFYING_ABSENCE_TYPES.contains(absence.type()))
                .map(Absence::date)
                .collect(Collectors.toUnmodifiableSet());
    }

    public static boolean isAbsentEveryWorkingDay(Collection<Absence> absences, YearMonth month) {
        Objects.requireNonNull(month, "month must not be null");

        Set<LocalDate> absentDays = qualifyingAbsentDays(absences);
        return month.atDay(1).datesUntil(month.atEndOfMonth().plusDays(1))
                .filter(OfficeCalendarUtil::isWorkingDay)
                .allMatch(absentDays::contains);
    }
}
