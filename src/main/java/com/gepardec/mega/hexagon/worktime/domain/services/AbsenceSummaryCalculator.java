package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Summarises approved absences per type on expected working days, doctor's visit time and the vacation balance.
 * A {@code null} vacation balance means unknown and is passed through.
 */
public final class AbsenceSummaryCalculator {

    private AbsenceSummaryCalculator() {
    }

    public static AbsenceSummary calculate(
            Collection<Absence> absences,
            Set<LocalDate> expectedWorkingDays,
            Collection<? extends WorkTimeBooking> bookings,
            BigDecimal availableVacationDays
    ) {
        Objects.requireNonNull(absences, "absences must not be null");
        Objects.requireNonNull(expectedWorkingDays, "expectedWorkingDays must not be null");
        Objects.requireNonNull(bookings, "bookings must not be null");

        Map<AbsenceType, Set<LocalDate>> daysPerType = new EnumMap<>(AbsenceType.class);
        absences.stream()
                .filter(Absence::approved)
                .filter(absence -> expectedWorkingDays.contains(absence.date()))
                .forEach(absence -> daysPerType.computeIfAbsent(absence.type(), ignored -> new HashSet<>()).add(absence.date()));

        return new AbsenceSummary(
                count(daysPerType, AbsenceType.VACATION),
                count(daysPerType, AbsenceType.COMPENSATORY_TIME_OFF),
                count(daysPerType, AbsenceType.NURSING),
                count(daysPerType, AbsenceType.MATERNITY_LEAVE),
                count(daysPerType, AbsenceType.EXTERNAL_TRAINING),
                count(daysPerType, AbsenceType.CONFERENCE),
                count(daysPerType, AbsenceType.MATERNITY_PROTECTION),
                count(daysPerType, AbsenceType.FATHER_MONTH),
                count(daysPerType, AbsenceType.PAID_SPECIAL_LEAVE),
                count(daysPerType, AbsenceType.NON_PAID_VACATION),
                count(daysPerType, AbsenceType.PAID_SICK_LEAVE),
                doctorsVisitTime(bookings),
                availableVacationDays
        );
    }

    private static int count(Map<AbsenceType, Set<LocalDate>> daysPerType, AbsenceType type) {
        return daysPerType.getOrDefault(type, Set.of()).size();
    }

    private static Duration doctorsVisitTime(Collection<? extends WorkTimeBooking> bookings) {
        return bookings.stream()
                .filter(ProjectBooking.class::isInstance)
                .map(ProjectBooking.class::cast)
                .filter(ProjectBooking::isDoctorVisit)
                .map(booking -> Duration.between(booking.from(), booking.to()))
                .reduce(Duration.ZERO, Duration::plus);
    }
}
