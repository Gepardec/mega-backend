package com.gepardec.mega.hexagon.monthend.domain.services;

import com.gepardec.mega.hexagon.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Decides whether an employee was absent for an entire month. Only absences approved in ZEP count. Home office and
 * external training are not absences for this decision; every other absence type is.
 */
public final class FullMonthAbsencePolicy {

    private static final Set<AbsenceType> NON_QUALIFYING_ABSENCE_TYPES =
            EnumSet.of(AbsenceType.HOME_OFFICE, AbsenceType.EXTERNAL_TRAINING);

    private FullMonthAbsencePolicy() {
    }

    public static Set<LocalDate> qualifyingAbsentDays(Absences absences) {
        Objects.requireNonNull(absences, "absences must not be null");

        return absences.approved().excluding(NON_QUALIFYING_ABSENCE_TYPES).dates();
    }

    public static boolean isAbsentEveryWorkingDay(Absences absences, YearMonth month) {
        Objects.requireNonNull(month, "month must not be null");

        Set<LocalDate> absentDays = qualifyingAbsentDays(absences);
        return month.atDay(1).datesUntil(month.atEndOfMonth().plusDays(1))
                .filter(OfficeCalendarUtil::isWorkingDay)
                .allMatch(absentDays::contains);
    }
}
