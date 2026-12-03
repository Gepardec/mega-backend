package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import com.gepardec.mega.hexagon.worktime.domain.model.JourneyBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;

class AbsenceSummaryCalculatorTest {

    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);
    private static final Set<LocalDate> MONDAY_TO_FRIDAY = Set.copyOf(OfficeCalendarUtil.getWorkingDaysForYearMonth(OCTOBER));

    @Test
    void calculate_whenApprovedVacationWeek_thenCountsItsWorkingDays() {
        List<Absence> absences = approved(AbsenceType.VACATION, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 18));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, List.of(), null);

        assertThat(summary.vacationDays()).isEqualTo(5);
    }

    @Test
    void calculate_whenHolidayInsideAbsence_thenHolidayNotCounted() {
        List<Absence> absences = approved(AbsenceType.VACATION, LocalDate.of(2026, 10, 26), LocalDate.of(2026, 10, 27));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, List.of(), null);

        assertThat(summary.vacationDays()).isOne();
    }

    @Test
    void calculate_whenPartTimeWeekdays_thenOnlyExpectedDaysCounted() {
        Set<LocalDate> mondayToThursday = MONDAY_TO_FRIDAY.stream()
                .filter(date -> date.getDayOfWeek() != DayOfWeek.FRIDAY)
                .collect(Collectors.toSet());
        List<Absence> absences = approved(AbsenceType.VACATION, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 16));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), mondayToThursday, List.of(), null);

        assertThat(summary.vacationDays()).isEqualTo(4);
    }

    @Test
    void calculate_whenAbsenceNotApproved_thenNotCountedForAnyType() {
        List<Absence> absences = List.of(
                new Absence(LocalDate.of(2026, 10, 12), AbsenceType.VACATION, false),
                new Absence(LocalDate.of(2026, 10, 13), AbsenceType.VACATION, false));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, List.of(), null);

        assertThat(summary).isEqualTo(new AbsenceSummary(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, Duration.ZERO, null));
    }

    @Test
    void calculate_whenEachTypeHasOneApprovedDay_thenEachTypeReportedSeparatelyAndHomeOfficeExcluded() {
        List<Absence> absences = new ArrayList<>();
        LocalDate date = LocalDate.of(2026, 10, 1);
        for (AbsenceType type : AbsenceType.values()) {
            absences.add(new Absence(date, type, true));
        }

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, List.of(), null);

        assertThat(summary).isEqualTo(new AbsenceSummary(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, Duration.ZERO, null));
    }

    @Test
    void calculate_whenNoApprovedAbsenceOfType_thenZeroForThatType() {
        List<Absence> absences = approved(AbsenceType.PAID_SICK_LEAVE, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 1));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, List.of(), null);

        assertThat(summary.paidSickLeaveDays()).isOne();
        assertThat(summary.vacationDays()).isZero();
        assertThat(summary.nursingDays()).isZero();
    }

    @Test
    void calculate_whenSickLeaveStartedInPreviousMonth_thenOnlyDaysInsideMonthCount() {
        // the absence port delivers absences clipped to the payroll month
        List<Absence> absences = approved(AbsenceType.PAID_SICK_LEAVE, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 2));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, List.of(), null);

        assertThat(summary.paidSickLeaveDays()).isEqualTo(2);
    }

    @Test
    void calculate_whenDaysOutsideExpectedWorkingDays_thenIgnored() {
        List<Absence> absences = approved(AbsenceType.PAID_SICK_LEAVE, LocalDate.of(2026, 9, 24), LocalDate.of(2026, 10, 2));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, List.of(), null);

        assertThat(summary.paidSickLeaveDays()).isEqualTo(2);
    }

    @Test
    void calculate_whenDuplicateVacationEntries_thenEachDayCountedOnce() {
        List<Absence> absences = new ArrayList<>(approved(AbsenceType.VACATION, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 13)));
        absences.addAll(approved(AbsenceType.VACATION, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 13)));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, List.of(), null);

        assertThat(summary.vacationDays()).isEqualTo(2);
    }

    @Test
    void calculate_whenDoctorVisitsBooked_thenDurationsSummed() {
        List<WorkTimeBooking> bookings = List.of(
                projectBooking(LocalDateTime.of(2026, 10, 5, 8, 0), Duration.ofMinutes(90), ProjectBooking.DOCTOR_VISIT_PROCESS),
                projectBooking(LocalDateTime.of(2026, 10, 7, 14, 0), Duration.ofHours(2), ProjectBooking.DOCTOR_VISIT_PROCESS));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(List.of()), MONDAY_TO_FRIDAY, bookings, null);

        assertThat(summary.doctorsVisitTime()).isEqualTo(Duration.ofMinutes(210));
    }

    @Test
    void calculate_whenOnlyOtherInternalBookingsAndJourneys_thenNoDoctorVisitTime() {
        List<WorkTimeBooking> bookings = List.of(
                projectBooking(LocalDateTime.of(2026, 10, 5, 8, 0), Duration.ofHours(4), "234"),
                Instancio.create(JourneyBooking.class));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(List.of()), MONDAY_TO_FRIDAY, bookings, null);

        assertThat(summary.doctorsVisitTime()).isZero();
    }

    @Test
    void calculate_whenVacationBalanceKnown_thenFractionPassedThrough() {
        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(List.of()), MONDAY_TO_FRIDAY, List.of(), new BigDecimal("12.5"));

        assertThat(summary.availableVacationDays()).isEqualByComparingTo("12.5");
    }

    @Test
    void calculate_whenVacationBalanceUnknown_thenCountsStillReportedAndBalanceNull() {
        List<Absence> absences = approved(AbsenceType.VACATION, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 12));
        List<WorkTimeBooking> bookings = List.of(
                projectBooking(LocalDateTime.of(2026, 10, 5, 8, 0), Duration.ofHours(1), ProjectBooking.DOCTOR_VISIT_PROCESS));

        AbsenceSummary summary = AbsenceSummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY, bookings, null);

        assertThat(summary.vacationDays()).isOne();
        assertThat(summary.doctorsVisitTime()).isEqualTo(Duration.ofHours(1));
        assertThat(summary.availableVacationDays()).isNull();
    }

    private static List<Absence> approved(AbsenceType type, LocalDate from, LocalDate toInclusive) {
        return from.datesUntil(toInclusive.plusDays(1))
                .map(date -> new Absence(date, type, true))
                .toList();
    }

    private static ProjectBooking projectBooking(LocalDateTime from, Duration duration, String process) {
        return Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::from), from)
                .set(field(ProjectBooking::to), from.plus(duration))
                .set(field(ProjectBooking::process), process)
                .create();
    }
}
