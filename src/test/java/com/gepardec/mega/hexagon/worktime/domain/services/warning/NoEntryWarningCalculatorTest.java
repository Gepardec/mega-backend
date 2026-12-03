package com.gepardec.mega.hexagon.worktime.domain.services.warning;

import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeEvaluation;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeWarning;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeWarningType;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;

class NoEntryWarningCalculatorTest {
    private static final LocalDate MONDAY = LocalDate.of(2026, 5, 4);
    private static final LocalDate TUESDAY = LocalDate.of(2026, 5, 5);
    private static final LocalDate WEDNESDAY = LocalDate.of(2026, 5, 6);
    private static final LocalDate THURSDAY = LocalDate.of(2026, 5, 7);
    private static final LocalDate FRIDAY = LocalDate.of(2026, 5, 8);

    private final NoEntryWarningCalculator calculator = new NoEntryWarningCalculator();

    @Test
    void calculate_returnsOnlyPastExpectedUnbookedUnexcusedDays() {
        WorkTimeEvaluation evaluation = evaluation(
                Set.of(MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY),
                List.of(new Absence(WEDNESDAY, AbsenceType.VACATION, true)),
                THURSDAY);

        assertThat(calculator.calculate(evaluation))
                .containsExactly(new WorkTimeWarning(MONDAY, WorkTimeWarningType.NO_TIME_ENTRY, null));
    }

    @Test
    void calculate_whenDayCoveredOnlyByUnapprovedVacation_thenDayIsFlagged() {
        WorkTimeEvaluation evaluation = evaluation(
                Set.of(TUESDAY, WEDNESDAY),
                List.of(new Absence(WEDNESDAY, AbsenceType.VACATION, false)),
                THURSDAY);

        assertThat(calculator.calculate(evaluation))
                .containsExactly(new WorkTimeWarning(WEDNESDAY, WorkTimeWarningType.NO_TIME_ENTRY, null));
    }

    @Test
    void calculate_whenDayCoveredOnlyByApprovedHomeOffice_thenDayIsFlagged() {
        WorkTimeEvaluation evaluation = evaluation(
                Set.of(TUESDAY, WEDNESDAY),
                List.of(new Absence(WEDNESDAY, AbsenceType.HOME_OFFICE, true)),
                THURSDAY);

        assertThat(calculator.calculate(evaluation))
                .containsExactly(new WorkTimeWarning(WEDNESDAY, WorkTimeWarningType.NO_TIME_ENTRY, null));
    }

    /**
     * Builds an evaluation with a single booking on {@link #TUESDAY}.
     */
    private static WorkTimeEvaluation evaluation(Set<LocalDate> expectedWorkingDays, List<Absence> absences, LocalDate today) {
        ProjectBooking booking = Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::from), TUESDAY.atTime(8, 0))
                .set(field(ProjectBooking::to), TUESDAY.atTime(9, 0))
                .create();
        return Instancio.of(WorkTimeEvaluation.class)
                .set(field(WorkTimeEvaluation::bookings), new WorkTimeBookings(List.of(booking)))
                .set(field(WorkTimeEvaluation::expectedWorkingDays), expectedWorkingDays)
                .set(field(WorkTimeEvaluation::absences), new Absences(absences))
                .set(field(WorkTimeEvaluation::evaluationDate), today)
                .create();
    }
}
