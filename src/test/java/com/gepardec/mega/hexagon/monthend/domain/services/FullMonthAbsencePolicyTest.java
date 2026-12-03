package com.gepardec.mega.hexagon.monthend.domain.services;

import com.gepardec.mega.hexagon.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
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

        assertThat(FullMonthAbsencePolicy.qualifyingAbsentDays(List.of(
                new Absence(homeOfficeDay, AbsenceType.HOME_OFFICE, true),
                new Absence(externalTrainingDay, AbsenceType.EXTERNAL_TRAINING, true),
                new Absence(vacationDay, AbsenceType.VACATION, true)
        ))).containsExactly(vacationDay);
    }

    @Test
    void qualifyingAbsentDays_shouldCountDayWithSeveralAbsencesOnce() {
        LocalDate day = LocalDate.of(2026, 3, 4);

        assertThat(FullMonthAbsencePolicy.qualifyingAbsentDays(List.of(
                new Absence(day, AbsenceType.VACATION, true),
                new Absence(day, AbsenceType.PAID_SICK_LEAVE, true)
        ))).containsExactly(day);
    }

    @Test
    void isAbsentEveryWorkingDay_shouldBeTrue_whenOnVacationEveryWorkingDay() {
        assertThat(FullMonthAbsencePolicy.isAbsentEveryWorkingDay(absencesOnEveryWorkingDay(AbsenceType.VACATION), MONTH)).isTrue();
    }

    @Test
    void isAbsentEveryWorkingDay_shouldBeFalse_whenPresentOnOneWorkingDay() {
        List<Absence> absences = absencesOnEveryWorkingDay(AbsenceType.VACATION);

        assertThat(FullMonthAbsencePolicy.isAbsentEveryWorkingDay(absences.subList(0, absences.size() - 1), MONTH)).isFalse();
    }

    @Test
    void isAbsentEveryWorkingDay_shouldBeFalse_whenOnlyHomeOfficeEveryWorkingDay() {
        assertThat(FullMonthAbsencePolicy.isAbsentEveryWorkingDay(absencesOnEveryWorkingDay(AbsenceType.HOME_OFFICE), MONTH)).isFalse();
    }

    private static List<Absence> absencesOnEveryWorkingDay(AbsenceType type) {
        return workingDays()
                .map(day -> new Absence(day, type, true))
                .toList();
    }

    private static Stream<LocalDate> workingDays() {
        return MONTH.atDay(1).datesUntil(MONTH.atEndOfMonth().plusDays(1))
                .filter(OfficeCalendarUtil::isWorkingDay);
    }
}
