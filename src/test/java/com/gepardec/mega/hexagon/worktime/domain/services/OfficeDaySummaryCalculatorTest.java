package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class OfficeDaySummaryCalculatorTest {

    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);
    private static final Set<LocalDate> MONDAY_TO_FRIDAY = Set.copyOf(OfficeCalendarUtil.getWorkingDaysForYearMonth(OCTOBER));

    @Test
    void calculate_whenNoApprovedAbsences_thenAllExpectedDaysAreOfficeDays() {
        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(List.of()), MONDAY_TO_FRIDAY);

        assertThat(summary).isEqualTo(new OfficeDaySummary(21, 0, 5));
    }

    @Test
    void calculate_whenHomeOfficeAndVacation_thenBothReduceOfficeDays() {
        List<Absence> absences = new ArrayList<>();
        absences.add(approved(LocalDate.of(2026, 10, 6), AbsenceType.HOME_OFFICE));
        absences.add(approved(LocalDate.of(2026, 10, 9), AbsenceType.HOME_OFFICE));
        absences.addAll(approvedRange(AbsenceType.VACATION, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 16)));

        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY);

        assertThat(summary.officeDays()).isEqualTo(14);
    }

    @Test
    void calculate_whenAbsenceNotApproved_thenOfficeDaysEqualExpectedDays() {
        List<Absence> absences = List.of(new Absence(LocalDate.of(2026, 10, 12), AbsenceType.VACATION, false));

        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY);

        assertThat(summary.officeDays()).isEqualTo(MONDAY_TO_FRIDAY.size());
    }

    @Test
    void calculate_whenAbsencesOverlap_thenDayReducedOnce() {
        LocalDate day = LocalDate.of(2026, 10, 7);
        List<Absence> absences = List.of(approved(day, AbsenceType.HOME_OFFICE), approved(day, AbsenceType.VACATION));

        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY);

        assertThat(summary.officeDays()).isEqualTo(20);
    }

    @Test
    void calculate_whenPartTimeMondayToThursday_thenNoFridaysAtTheOffice() {
        Set<LocalDate> mondayToThursday = MONDAY_TO_FRIDAY.stream()
                .filter(date -> date.getDayOfWeek() != DayOfWeek.FRIDAY)
                .collect(Collectors.toSet());

        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(List.of()), mondayToThursday);

        assertThat(summary).isEqualTo(new OfficeDaySummary(16, 0, 0));
    }

    @Test
    void calculate_whenEmploymentStartsMidMonth_thenOnlyDaysFromStartCount() {
        Set<LocalDate> fromNineteenth = MONDAY_TO_FRIDAY.stream()
                .filter(date -> !date.isBefore(LocalDate.of(2026, 10, 19)))
                .collect(Collectors.toSet());

        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(List.of()), fromNineteenth);

        assertThat(summary.officeDays()).isEqualTo(9);
    }

    @Test
    void calculate_whenHomeOfficeOnWorkingDaysAndSaturday_thenOnlyWorkingDaysCounted() {
        List<Absence> absences = List.of(
                approved(LocalDate.of(2026, 10, 6), AbsenceType.HOME_OFFICE),
                approved(LocalDate.of(2026, 10, 7), AbsenceType.HOME_OFFICE),
                approved(LocalDate.of(2026, 10, 10), AbsenceType.HOME_OFFICE));

        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY);

        assertThat(summary.homeOfficeDays()).isEqualTo(2);
    }

    @Test
    void calculate_whenUnapprovedHomeOffice_thenNotCountedAsHomeOffice() {
        List<Absence> absences = List.of(new Absence(LocalDate.of(2026, 10, 6), AbsenceType.HOME_OFFICE, false));

        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY);

        assertThat(summary.homeOfficeDays()).isZero();
    }

    @Test
    void calculate_whenHomeOfficeFridayAndVacationWeek_thenThreeFridaysAtTheOffice() {
        List<Absence> absences = new ArrayList<>();
        absences.add(approved(LocalDate.of(2026, 10, 9), AbsenceType.HOME_OFFICE));
        absences.addAll(approvedRange(AbsenceType.VACATION, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 16)));

        OfficeDaySummary summary = OfficeDaySummaryCalculator.calculate(new Absences(absences), MONDAY_TO_FRIDAY);

        assertThat(summary.fridaysAtTheOffice()).isEqualTo(3);
    }

    private static Absence approved(LocalDate date, AbsenceType type) {
        return new Absence(date, type, true);
    }

    private static List<Absence> approvedRange(AbsenceType type, LocalDate from, LocalDate toInclusive) {
        return from.datesUntil(toInclusive.plusDays(1)).map(date -> approved(date, type)).toList();
    }
}
