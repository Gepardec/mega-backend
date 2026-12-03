package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.shared.domain.util.OfficeCalendarUtil;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import com.gepardec.mega.hexagon.worktime.domain.model.HoursSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.JourneyBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;
import org.instancio.Instancio;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;

class HoursSummaryCalculatorTest {

    private static final YearMonth OCTOBER = YearMonth.of(2026, 10);
    private static final LocalDate END_OF_OCTOBER = OCTOBER.atEndOfMonth();
    private static final Map<LocalDate, Duration> EIGHT_HOURS_IN_OCTOBER = hoursPerWorkingDay(OCTOBER, Duration.ofHours(8));

    @Nested
    class TotalAndBillableHours {

        @Test
        void calculate_whenBillableNonBillableAndJourney_thenTotalIncludesJourney() {
            List<WorkTimeBooking> bookings = List.of(
                    projectBooking(LocalDate.of(2026, 10, 1), 100, true),
                    projectBooking(LocalDate.of(2026, 10, 2), 40, false),
                    journey(LocalDate.of(2026, 10, 5), 6, false));

            HoursSummary summary = HoursSummaryCalculator.calculate(bookings, new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.totalTime()).isEqualTo(Duration.ofHours(146));
            assertThat(summary.billableTime()).isEqualTo(Duration.ofHours(100));
        }

        @Test
        void calculate_whenNoBookings_thenZeroHours() {
            HoursSummary summary = HoursSummaryCalculator.calculate(List.of(), new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.totalTime()).isZero();
            assertThat(summary.billableTime()).isZero();
        }
    }

    @Nested
    class BillablePercentage {

        @Test
        void calculate_whenBillableShare_thenRoundedToTwoDecimals() {
            List<WorkTimeBooking> bookings = List.of(
                    projectBooking(LocalDate.of(2026, 10, 1), 100, true),
                    projectBooking(LocalDate.of(2026, 10, 2), 46, false));

            HoursSummary summary = HoursSummaryCalculator.calculate(bookings, new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.billablePercentage()).isEqualByComparingTo("68.49");
        }

        @Test
        void calculate_whenNoHours_thenZeroPercent() {
            HoursSummary summary = HoursSummaryCalculator.calculate(List.of(), new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.billablePercentage()).isEqualByComparingTo("0");
        }
    }

    @Nested
    class Overtime {

        @Test
        void calculate_whenPastMonthWithMoreHoursThanTarget_thenPositiveOvertime() {
            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 1), 170, true)), new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(EIGHT_HOURS_IN_OCTOBER).hasSize(21);
            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(2));
        }

        @Test
        void calculate_whenPastMonthWithFewerHoursThanTarget_thenNegativeOvertime() {
            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 1), 160, true)), new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(-8));
        }

        @Test
        void calculate_whenCurrentMonth_thenEvaluatedUpToToday() {
            YearMonth november = YearMonth.of(2026, 11);
            List<WorkTimeBooking> bookings = List.of(
                    projectBooking(LocalDate.of(2026, 11, 2), 9, true),
                    projectBooking(LocalDate.of(2026, 11, 3), 9, true),
                    projectBooking(LocalDate.of(2026, 11, 4), 8, true),
                    projectBooking(LocalDate.of(2026, 11, 5), 8, true));

            HoursSummary summary = HoursSummaryCalculator.calculate(
                    bookings, new Absences(List.of()), hoursPerWorkingDay(november, Duration.ofHours(8)), LocalDate.of(2026, 11, 4));

            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(2));
            assertThat(summary.totalTime()).isEqualTo(Duration.ofHours(34));
        }

        @Test
        void calculate_whenFutureVacationInCurrentMonth_thenTargetNotReduced() {
            YearMonth november = YearMonth.of(2026, 11);
            List<Absence> absences = List.of(approved(LocalDate.of(2026, 11, 20), AbsenceType.VACATION));

            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(), new Absences(absences), hoursPerWorkingDay(november, Duration.ofHours(8)), LocalDate.of(2026, 11, 4));

            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(-24));
        }

        @Test
        void calculate_whenFutureMonth_thenZeroOvertime() {
            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 1), 8, true)), new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, null);

            assertThat(summary.overtime()).isZero();
        }

        @Test
        void calculate_whenWorkOnSaturday_thenCountsAsWorkedHours() {
            List<WorkTimeBooking> bookings = List.of(
                    projectBooking(LocalDate.of(2026, 10, 1), 168, true),
                    projectBooking(LocalDate.of(2026, 10, 10), 4, true));

            HoursSummary summary = HoursSummaryCalculator.calculate(bookings, new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(4));
        }

        @Test
        void calculate_whenNoRegularWorkingTimes_thenOvertimeUnknownButTotalsReported() {
            List<WorkTimeBooking> bookings = List.of(
                    projectBooking(LocalDate.of(2026, 10, 1), 3, true),
                    projectBooking(LocalDate.of(2026, 10, 2), 1, false));

            HoursSummary summary = HoursSummaryCalculator.calculate(bookings, new Absences(List.of()), null, END_OF_OCTOBER);

            assertThat(summary.overtime()).isNull();
            assertThat(summary.totalTime()).isEqualTo(Duration.ofHours(4));
            assertThat(summary.billableTime()).isEqualTo(Duration.ofHours(3));
            assertThat(summary.billablePercentage()).isEqualByComparingTo("75.00");
        }
    }

    @Nested
    class TargetHours {

        @Test
        void calculate_whenFractionalRegularHours_thenKept() {
            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(), new Absences(List.of()), hoursPerWorkingDay(OCTOBER, Duration.ofMinutes(450)), END_OF_OCTOBER);

            assertThat(summary.overtime()).isEqualTo(Duration.ofMinutes(-9450));
        }

        @Test
        void calculate_whenRegularWorkingTimeChangesMidMonth_thenEachDayUsesItsHours() {
            Map<LocalDate, Duration> hours = EIGHT_HOURS_IN_OCTOBER.keySet().stream()
                    .collect(Collectors.toMap(Function.identity(),
                            date -> date.isAfter(LocalDate.of(2026, 10, 15)) ? Duration.ofHours(4) : Duration.ofHours(8)));

            HoursSummary summary = HoursSummaryCalculator.calculate(List.of(), new Absences(List.of()), hours, END_OF_OCTOBER);

            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(-(11 * 8 + 10 * 4)));
        }

        @Test
        void calculate_whenPublicHoliday_thenNoTargetForThatDay() {
            HoursSummary summary = HoursSummaryCalculator.calculate(List.of(), new Absences(List.of()), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(EIGHT_HOURS_IN_OCTOBER).doesNotContainKey(LocalDate.of(2026, 10, 26));
            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(-168));
        }
    }

    @Nested
    class TargetReducingAbsences {

        @Test
        void calculate_whenApprovedVacation_thenTargetReduced() {
            List<Absence> absences = approvedRange(AbsenceType.VACATION, LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 16));

            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 1), 130, true)), new Absences(absences), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(2));
        }

        @Test
        void calculate_whenCompensatoryTimeOff_thenTargetNotReduced() {
            List<Absence> absences = List.of(approved(LocalDate.of(2026, 10, 12), AbsenceType.COMPENSATORY_TIME_OFF));

            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 1), 160, true)), new Absences(absences), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.overtime()).isEqualTo(Duration.ofHours(-8));
        }

        @Test
        void calculate_whenHomeOffice_thenFullTargetForThatDay() {
            List<Absence> absences = List.of(approved(LocalDate.of(2026, 10, 12), AbsenceType.HOME_OFFICE));

            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 1), 168, true)), new Absences(absences), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.overtime()).isZero();
        }

        @Test
        void calculate_whenSickLeaveStartedInPreviousMonth_thenDaysInsideMonthReduceTarget() {
            List<Absence> absences = approvedRange(AbsenceType.PAID_SICK_LEAVE, LocalDate.of(2026, 9, 24), LocalDate.of(2026, 10, 2));

            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 5), 152, true)), new Absences(absences), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.overtime()).isZero();
        }

        @Test
        void calculate_whenAbsenceNotApproved_thenTargetNotReduced() {
            List<Absence> absences = List.of(new Absence(LocalDate.of(2026, 10, 12), AbsenceType.VACATION, false));

            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 1), 168, true)), new Absences(absences), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.overtime()).isZero();
        }

        @Test
        void calculate_whenAbsencesOverlap_thenDayReducedOnce() {
            LocalDate day = LocalDate.of(2026, 10, 12);
            List<Absence> absences = List.of(approved(day, AbsenceType.VACATION), approved(day, AbsenceType.PAID_SICK_LEAVE));

            HoursSummary summary = HoursSummaryCalculator.calculate(
                    List.of(projectBooking(LocalDate.of(2026, 10, 1), 160, true)), new Absences(absences), EIGHT_HOURS_IN_OCTOBER, END_OF_OCTOBER);

            assertThat(summary.overtime()).isZero();
        }
    }

    private static Map<LocalDate, Duration> hoursPerWorkingDay(YearMonth month, Duration hours) {
        return OfficeCalendarUtil.getWorkingDaysForYearMonth(month).stream()
                .collect(Collectors.toMap(Function.identity(), ignored -> hours));
    }

    private static Absence approved(LocalDate date, AbsenceType type) {
        return new Absence(date, type, true);
    }

    private static List<Absence> approvedRange(AbsenceType type, LocalDate from, LocalDate toInclusive) {
        return from.datesUntil(toInclusive.plusDays(1)).map(date -> approved(date, type)).toList();
    }

    // The calculator only sums durations, so a booking may cover the hours of many days to keep the scenarios short.
    private static ProjectBooking projectBooking(LocalDate date, long hours, boolean billable) {
        return Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::from), date.atStartOfDay())
                .set(field(ProjectBooking::to), date.atStartOfDay().plusHours(hours))
                .set(field(ProjectBooking::billable), billable)
                .create();
    }

    private static JourneyBooking journey(LocalDate date, long hours, boolean billable) {
        return Instancio.of(JourneyBooking.class)
                .set(field(JourneyBooking::from), date.atStartOfDay())
                .set(field(JourneyBooking::to), date.atStartOfDay().plusHours(hours))
                .set(field(JourneyBooking::billable), billable)
                .create();
    }
}
