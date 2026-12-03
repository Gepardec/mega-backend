package com.gepardec.mega.hexagon.worktime.domain.services;

import com.gepardec.mega.hexagon.shared.domain.model.Role;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTime;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;
import com.gepardec.mega.hexagon.user.domain.model.User;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;

class ExpectedWorkingTimeTest {

    private final ExpectedWorkingTime expectedWorkingTime = new ExpectedWorkingTime();

    @Test
    void expectedWorkingDays_intersectsCalendarEmploymentAndNonZeroWeekdays() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2026, 5, 6), null)));
        RegularWorkingTimes regularWorkingTimes = times(regular(null, 8, 0, 8, 8, 8, 0, 0));

        assertThat(expectedWorkingTime.expectedWorkingDays(user, regularWorkingTimes, YearMonth.of(2026, 5)))
                .allMatch(date -> !date.isBefore(LocalDate.of(2026, 5, 6)))
                .noneMatch(date -> DayOfWeek.TUESDAY.equals(date.getDayOfWeek()));
    }

    @Test
    void expectedWorkingDays_noActiveEmploymentReturnsEmptySet() {
        User user = user(new EmploymentPeriods(List.of()));

        assertThat(expectedWorkingTime.expectedWorkingDays(user, times(), YearMonth.of(2026, 5))).isEmpty();
    }

    @Test
    void expectedWorkingDays_doesNotApplyMidMonthScheduleRetroactively() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)));
        RegularWorkingTimes regularWorkingTimes = times(
                regular(LocalDate.of(2020, 1, 1), 8, 8, 8, 8, 8, 0, 0),
                regular(LocalDate.of(2026, 5, 15), 0, 0, 0, 0, 0, 0, 0));

        assertThat(expectedWorkingTime.expectedWorkingDays(user, regularWorkingTimes, YearMonth.of(2026, 5))).isNotEmpty();
    }

    @Test
    void expectedWorkingDays_whenWorkingWeekdaysChangeMidMonth_thenUsesScheduleValidOnEachDay() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)));
        RegularWorkingTimes regularWorkingTimes = times(
                weekdays(LocalDate.of(2020, 1, 1), 8),
                regular(LocalDate.of(2026, 10, 16), 8, 8, 8, 8, 0, 0, 0));

        Set<LocalDate> result = expectedWorkingTime.expectedWorkingDays(user, regularWorkingTimes, YearMonth.of(2026, 10));

        assertThat(result).hasSize(18)
                .filteredOn(date -> DayOfWeek.FRIDAY.equals(date.getDayOfWeek()))
                .containsExactlyInAnyOrder(LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 9));
    }

    @Test
    void expectedWorkingDays_whenEmploymentEndsMidMonth_thenOnlyDaysUntilEnd() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 10, 15))));

        assertThat(expectedWorkingTime.expectedWorkingDays(user, times(weekdays(null, 8)), YearMonth.of(2026, 10)))
                .hasSize(11)
                .allMatch(date -> !date.isAfter(LocalDate.of(2026, 10, 15)));
    }

    @Test
    void expectedWorkingHours_whenFractionalRegularHours_thenKeepsFraction() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)));
        RegularWorkingTimes regularWorkingTimes = times(new RegularWorkingTime(null, weekdayHours(Duration.ofMinutes(450))));

        Optional<Map<LocalDate, Duration>> result = expectedWorkingTime.expectedWorkingHours(user, regularWorkingTimes, YearMonth.of(2026, 10));

        assertThat(result).isPresent();
        assertThat(result.get()).hasSize(21)
                .containsEntry(LocalDate.of(2026, 10, 1), Duration.ofMinutes(450));
        assertThat(result.get().values().stream().reduce(Duration.ZERO, Duration::plus))
                .isEqualTo(Duration.ofMinutes(450 * 21));
    }

    @Test
    void expectedWorkingHours_whenRegularWorkingTimeChangesMidMonth_thenUsesTimeValidOnEachDay() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)));
        RegularWorkingTimes regularWorkingTimes = times(
                weekdays(LocalDate.of(2020, 1, 1), 8),
                weekdays(LocalDate.of(2026, 10, 16), 4));

        Map<LocalDate, Duration> result = expectedWorkingTime.expectedWorkingHours(user, regularWorkingTimes, YearMonth.of(2026, 10)).orElseThrow();

        assertThat(result)
                .containsEntry(LocalDate.of(2026, 10, 15), Duration.ofHours(8))
                .containsEntry(LocalDate.of(2026, 10, 16), Duration.ofHours(4))
                .containsEntry(LocalDate.of(2026, 10, 30), Duration.ofHours(4));
    }

    @Test
    void expectedWorkingHours_whenPublicHoliday_thenDayExcluded() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)));

        Map<LocalDate, Duration> result = expectedWorkingTime.expectedWorkingHours(user, times(weekdays(null, 8)), YearMonth.of(2026, 10)).orElseThrow();

        assertThat(result).doesNotContainKey(LocalDate.of(2026, 10, 26))
                .doesNotContainKey(LocalDate.of(2026, 10, 10));
    }

    @Test
    void expectedWorkingHours_whenEmploymentStartsMidMonth_thenOnlyDaysFromStart() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2026, 10, 19), null)));

        Map<LocalDate, Duration> result = expectedWorkingTime.expectedWorkingHours(user, times(weekdays(null, 8)), YearMonth.of(2026, 10)).orElseThrow();

        assertThat(result).hasSize(9)
                .allSatisfy((date, hours) -> assertThat(date).isAfterOrEqualTo(LocalDate.of(2026, 10, 19)));
    }

    @Test
    void expectedWorkingHours_whenEmploymentEndsMidMonth_thenOnlyDaysUntilEnd() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 10, 15))));

        Map<LocalDate, Duration> result = expectedWorkingTime.expectedWorkingHours(user, times(weekdays(null, 8)), YearMonth.of(2026, 10)).orElseThrow();

        assertThat(result).hasSize(11)
                .containsKey(LocalDate.of(2026, 10, 15))
                .allSatisfy((date, hours) -> assertThat(date).isBeforeOrEqualTo(LocalDate.of(2026, 10, 15)));
    }

    @Test
    void expectedWorkingHours_whenNoRegularWorkingTimes_thenEmpty() {
        User user = user(new EmploymentPeriods(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)));

        assertThat(expectedWorkingTime.expectedWorkingHours(user, times(), YearMonth.of(2026, 10))).isEmpty();
    }

    private static RegularWorkingTimes times(RegularWorkingTime... regularWorkingTimes) {
        return new RegularWorkingTimes(List.of(regularWorkingTimes));
    }

    private static RegularWorkingTime weekdays(LocalDate start, long hours) {
        return regular(start, hours, hours, hours, hours, hours, 0, 0);
    }

    private static RegularWorkingTime regular(LocalDate start, long monday, long tuesday, long wednesday, long thursday,
                                              long friday, long saturday, long sunday) {
        Map<DayOfWeek, Duration> hours = new EnumMap<>(DayOfWeek.class);
        hours.put(DayOfWeek.MONDAY, Duration.ofHours(monday));
        hours.put(DayOfWeek.TUESDAY, Duration.ofHours(tuesday));
        hours.put(DayOfWeek.WEDNESDAY, Duration.ofHours(wednesday));
        hours.put(DayOfWeek.THURSDAY, Duration.ofHours(thursday));
        hours.put(DayOfWeek.FRIDAY, Duration.ofHours(friday));
        hours.put(DayOfWeek.SATURDAY, Duration.ofHours(saturday));
        hours.put(DayOfWeek.SUNDAY, Duration.ofHours(sunday));
        return new RegularWorkingTime(start, hours);
    }

    private static Map<DayOfWeek, Duration> weekdayHours(Duration perDay) {
        Map<DayOfWeek, Duration> hours = new EnumMap<>(DayOfWeek.class);
        for (DayOfWeek day : List.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)) {
            hours.put(day, perDay);
        }
        hours.put(DayOfWeek.SATURDAY, Duration.ZERO);
        hours.put(DayOfWeek.SUNDAY, Duration.ZERO);
        return hours;
    }

    private static User user(EmploymentPeriods employmentPeriods) {
        return Instancio.of(User.class)
                .set(field(User::employmentPeriods), employmentPeriods)
                .set(field(User::roles), Set.of(Role.EMPLOYEE))
                .create();
    }
}
