package com.gepardec.mega.hexagon.worktime.domain.model;

import org.instancio.Instancio;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;

class WorkTimeEvaluationTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final LocalDate TODAY = LocalDate.of(2026, 10, 20);
    private static final Absences NO_ABSENCES = new Absences(List.of());

    @Test
    void shouldRejectNullBookings() {
        assertThatNullPointerException()
                .isThrownBy(() -> new WorkTimeEvaluation(null, MONTH, TODAY, Set.of(), NO_ABSENCES, Set.of(), Set.of(), TravelAllowanceTasks.none()))
                .withMessage("bookings must not be null");
    }

    @Test
    void shouldRejectNullPayrollMonth() {
        assertThatNullPointerException()
                .isThrownBy(() -> new WorkTimeEvaluation(new WorkTimeBookings(List.of()), null, TODAY, Set.of(), NO_ABSENCES, Set.of(), Set.of(), TravelAllowanceTasks.none()))
                .withMessage("payrollMonth must not be null");
    }

    @Test
    void shouldRejectNullEvaluationDate() {
        assertThatNullPointerException()
                .isThrownBy(() -> new WorkTimeEvaluation(new WorkTimeBookings(List.of()), MONTH, null, Set.of(), NO_ABSENCES, Set.of(), Set.of(), TravelAllowanceTasks.none()))
                .withMessage("evaluationDate must not be null");
    }

    @Test
    void shouldRejectNullSets() {
        var bookings = new WorkTimeBookings(List.of());
        assertThatNullPointerException()
                .isThrownBy(() -> new WorkTimeEvaluation(bookings, MONTH, TODAY, null, NO_ABSENCES, Set.of(), Set.of(), TravelAllowanceTasks.none()))
                .withMessage("expectedWorkingDays must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new WorkTimeEvaluation(bookings, MONTH, TODAY, Set.of(), null, Set.of(), Set.of(), TravelAllowanceTasks.none()))
                .withMessage("absences must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new WorkTimeEvaluation(bookings, MONTH, TODAY, Set.of(), NO_ABSENCES, null, Set.of(), TravelAllowanceTasks.none()))
                .withMessage("billableProjectZepIds must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new WorkTimeEvaluation(bookings, MONTH, TODAY, Set.of(), NO_ABSENCES, Set.of(), null, TravelAllowanceTasks.none()))
                .withMessage("mealEntryDates must not be null");
        assertThatNullPointerException()
                .isThrownBy(() -> new WorkTimeEvaluation(bookings, MONTH, TODAY, Set.of(), NO_ABSENCES, Set.of(), Set.of(), null))
                .withMessage("travelAllowanceTasks must not be null");
    }

    @Test
    void shouldCopySetsIntoUnmodifiableSets() {
        LocalDate date = LocalDate.of(2026, 10, 5);
        Set<LocalDate> source = new HashSet<>(Set.of(date));

        WorkTimeEvaluation evaluation = Instancio.of(WorkTimeEvaluation.class)
                .set(field(WorkTimeEvaluation::expectedWorkingDays), source)
                .set(field(WorkTimeEvaluation::mealEntryDates), source)
                .set(field(WorkTimeEvaluation::billableProjectZepIds), new HashSet<>(Set.of(1)))
                .create();
        source.clear();

        assertThat(evaluation.expectedWorkingDays()).containsExactly(date);
        assertThat(evaluation.mealEntryDates()).containsExactly(date);
        assertThatThrownBy(() -> evaluation.expectedWorkingDays().add(date)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> evaluation.mealEntryDates().add(date)).isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> evaluation.billableProjectZepIds().add(2)).isInstanceOf(UnsupportedOperationException.class);
    }
}
