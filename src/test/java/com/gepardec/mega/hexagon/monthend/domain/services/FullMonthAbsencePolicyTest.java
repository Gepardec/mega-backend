package com.gepardec.mega.hexagon.monthend.domain.services;

import com.gepardec.mega.hexagon.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class FullMonthAbsencePolicyTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 3);

    @Test
    void qualifyingAbsentDays_shouldFilterHomeOfficeAndExternalTrainingButKeepVacation() {
        LocalDate homeOfficeDay = LocalDate.of(2026, 3, 2);
        LocalDate externalTrainingDay = LocalDate.of(2026, 3, 3);
        LocalDate vacationDay = LocalDate.of(2026, 3, 4);

        assertThat(FullMonthAbsencePolicy.qualifyingAbsentDays(new Absences(List.of(
                new Absence(homeOfficeDay, AbsenceType.HOME_OFFICE, true),
                new Absence(externalTrainingDay, AbsenceType.EXTERNAL_TRAINING, true),
                new Absence(vacationDay, AbsenceType.VACATION, true)
        )))).containsExactly(vacationDay);
    }

    @Test
    void qualifyingAbsentDays_shouldCountDayWithSeveralAbsencesOnce() {
        LocalDate day = LocalDate.of(2026, 3, 4);

        assertThat(FullMonthAbsencePolicy.qualifyingAbsentDays(new Absences(List.of(
                new Absence(day, AbsenceType.VACATION, true),
                new Absence(day, AbsenceType.PAID_SICK_LEAVE, true)
        )))).containsExactly(day);
    }

    @Test
    void isAbsentEveryWorkingDay_shouldBeTrue_whenOnVacationEveryWorkingDay() {
        Absences absences = new Absences(absencesOnEveryWorkingDay(AbsenceType.VACATION, true));

        assertThat(FullMonthAbsencePolicy.isAbsentEveryWorkingDay(absences, MONTH)).isTrue();
    }

    @Test
    void isAbsentEveryWorkingDay_shouldBeFalse_whenPresentOnOneWorkingDay() {
        List<Absence> absences = absencesOnEveryWorkingDay(AbsenceType.VACATION, true);

        assertThat(FullMonthAbsencePolicy.isAbsentEveryWorkingDay(new Absences(absences.subList(0, absences.size() - 1)), MONTH)).isFalse();
    }

    @Test
    void isAbsentEveryWorkingDay_shouldBeFalse_whenOnlyHomeOfficeEveryWorkingDay() {
        Absences absences = new Absences(absencesOnEveryWorkingDay(AbsenceType.HOME_OFFICE, true));

        assertThat(FullMonthAbsencePolicy.isAbsentEveryWorkingDay(absences, MONTH)).isFalse();
    }

    @Test
    void isAbsentEveryWorkingDay_shouldBeFalse_whenUnapprovedVacationCoversTheMonth() {
        Absences absences = new Absences(absencesOnEveryWorkingDay(AbsenceType.VACATION, false));

        assertThat(FullMonthAbsencePolicy.isAbsentEveryWorkingDay(absences, MONTH)).isFalse();
    }

    @Test
    void isAbsentEveryWorkingDay_shouldBeFalse_whenOneWorkingDayIsOnlyUnapproved() {
        List<Absence> absences = new ArrayList<>(absencesOnEveryWorkingDay(AbsenceType.VACATION, true));
        Absence last = absences.removeLast();
        absences.add(new Absence(last.date(), AbsenceType.VACATION, false));

        assertThat(FullMonthAbsencePolicy.isAbsentEveryWorkingDay(new Absences(absences), MONTH)).isFalse();
    }

    private static List<Absence> absencesOnEveryWorkingDay(AbsenceType type, boolean approved) {
        return workingDays()
                .map(day -> new Absence(day, type, approved))
                .toList();
    }

    private static Stream<LocalDate> workingDays() {
        return MONTH.atDay(1).datesUntil(MONTH.atEndOfMonth().plusDays(1))
                .filter(OfficeCalendarUtil::isWorkingDay);
    }
}
