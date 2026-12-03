package com.gepardec.mega.hexagon.worktime.adapter.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.Role;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.zep.rest.dto.ZepRegularWorkingTimes;
import com.gepardec.mega.zep.rest.service.RegularWorkingTimesService;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkTimeExpectedWorkingDaysAdapterTest {
    @Mock
    UserRepository userRepository;
    @Mock
    RegularWorkingTimesService regularWorkingTimesService;
    @InjectMocks
    WorkTimeExpectedWorkingDaysAdapter adapter;

    @Test
    void expectedWorkingDays_intersectsCalendarEmploymentAndNonZeroWeekdays() {
        UserId id = UserId.of(Instancio.create(UUID.class));
        ZepUsername username = Instancio.create(ZepUsername.class);
        User user = user(id, username, new EmploymentPeriods(
                new EmploymentPeriod(LocalDate.of(2026, 5, 6), null)));
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(regularWorkingTimesService.getRegularWorkingTimesByUsername(username.value())).thenReturn(List.of(
                ZepRegularWorkingTimes.builder().monday(8d).tuesday(0d).wednesday(8d)
                        .thursday(8d).friday(8d).saturday(0d).sunday(0d).build()));

        assertThat(adapter.expectedWorkingDays(id, YearMonth.of(2026, 5)))
                .allMatch(date -> !date.isBefore(LocalDate.of(2026, 5, 6)))
                .noneMatch(date -> DayOfWeek.TUESDAY.equals(date.getDayOfWeek()));
    }

    @Test
    void expectedWorkingDays_noActiveEmploymentReturnsEmptySet() {
        UserId id = UserId.of(Instancio.create(UUID.class));
        User user = user(id, Instancio.create(ZepUsername.class), EmploymentPeriods.empty());
        when(userRepository.findById(id)).thenReturn(Optional.of(user));

        assertThat(adapter.expectedWorkingDays(id, YearMonth.of(2026, 5))).isEmpty();
    }

    @Test
    void expectedWorkingDays_doesNotApplyMidMonthScheduleRetroactively() {
        UserId id = UserId.of(Instancio.create(UUID.class));
        ZepUsername username = Instancio.create(ZepUsername.class);
        User user = user(id, username, new EmploymentPeriods(
                new EmploymentPeriod(LocalDate.of(2020, 1, 1), null)));
        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        when(regularWorkingTimesService.getRegularWorkingTimesByUsername(username.value())).thenReturn(List.of(
                ZepRegularWorkingTimes.builder().startDate(LocalDateTime.of(2020, 1, 1, 0, 0))
                        .monday(8d).tuesday(8d).wednesday(8d).thursday(8d).friday(8d).build(),
                ZepRegularWorkingTimes.builder().startDate(LocalDateTime.of(2026, 5, 15, 0, 0))
                        .monday(0d).tuesday(0d).wednesday(0d).thursday(0d).friday(0d).build()));

        assertThat(adapter.expectedWorkingDays(id, YearMonth.of(2026, 5))).isNotEmpty();
    }

    @Test
    void expectedWorkingDays_whenWorkingWeekdaysChangeMidMonth_thenUsesScheduleValidOnEachDay() {
        UserId id = givenUser(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null),
                weekdays(LocalDateTime.of(2020, 1, 1, 0, 0), 8d),
                ZepRegularWorkingTimes.builder().startDate(LocalDateTime.of(2026, 10, 16, 0, 0))
                        .monday(8d).tuesday(8d).wednesday(8d).thursday(8d).friday(0d)
                        .saturday(0d).sunday(0d).build());

        Set<LocalDate> result = adapter.expectedWorkingDays(id, YearMonth.of(2026, 10));

        assertThat(result).hasSize(18)
                .filteredOn(date -> DayOfWeek.FRIDAY.equals(date.getDayOfWeek()))
                .containsExactlyInAnyOrder(LocalDate.of(2026, 10, 2), LocalDate.of(2026, 10, 9));
    }

    @Test
    void expectedWorkingHours_whenFractionalRegularHours_thenKeepsFraction() {
        UserId id = givenUser(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null),
                weekdays(null, 7.5));

        Optional<Map<LocalDate, Duration>> result = adapter.expectedWorkingHours(id, YearMonth.of(2026, 10));

        assertThat(result).isPresent();
        assertThat(result.get()).hasSize(21)
                .containsEntry(LocalDate.of(2026, 10, 1), Duration.ofMinutes(450));
        assertThat(result.get().values().stream().reduce(Duration.ZERO, Duration::plus))
                .isEqualTo(Duration.ofMinutes(450 * 21));
    }

    @Test
    void expectedWorkingHours_whenRegularWorkingTimeChangesMidMonth_thenUsesTimeValidOnEachDay() {
        UserId id = givenUser(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null),
                weekdays(LocalDateTime.of(2020, 1, 1, 0, 0), 8d),
                weekdays(LocalDateTime.of(2026, 10, 16, 0, 0), 4d));

        Map<LocalDate, Duration> result = adapter.expectedWorkingHours(id, YearMonth.of(2026, 10)).orElseThrow();

        assertThat(result)
                .containsEntry(LocalDate.of(2026, 10, 15), Duration.ofHours(8))
                .containsEntry(LocalDate.of(2026, 10, 16), Duration.ofHours(4))
                .containsEntry(LocalDate.of(2026, 10, 30), Duration.ofHours(4));
    }

    @Test
    void expectedWorkingHours_whenPublicHoliday_thenDayExcluded() {
        UserId id = givenUser(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null),
                weekdays(null, 8d));

        Map<LocalDate, Duration> result = adapter.expectedWorkingHours(id, YearMonth.of(2026, 10)).orElseThrow();

        assertThat(result).doesNotContainKey(LocalDate.of(2026, 10, 26))
                .doesNotContainKey(LocalDate.of(2026, 10, 10));
    }

    @Test
    void expectedWorkingHours_whenEmploymentStartsMidMonth_thenOnlyDaysFromStart() {
        UserId id = givenUser(new EmploymentPeriod(LocalDate.of(2026, 10, 19), null),
                weekdays(null, 8d));

        Map<LocalDate, Duration> result = adapter.expectedWorkingHours(id, YearMonth.of(2026, 10)).orElseThrow();

        assertThat(result).hasSize(9)
                .allSatisfy((date, hours) -> assertThat(date).isAfterOrEqualTo(LocalDate.of(2026, 10, 19)));
    }

    @Test
    void expectedWorkingHours_whenEmploymentEndsMidMonth_thenOnlyDaysUntilEnd() {
        UserId id = givenUser(new EmploymentPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 10, 15)),
                weekdays(null, 8d));

        Map<LocalDate, Duration> result = adapter.expectedWorkingHours(id, YearMonth.of(2026, 10)).orElseThrow();

        assertThat(result).hasSize(11)
                .containsKey(LocalDate.of(2026, 10, 15))
                .allSatisfy((date, hours) -> assertThat(date).isBeforeOrEqualTo(LocalDate.of(2026, 10, 15)));
    }

    @Test
    void expectedWorkingDays_whenEmploymentEndsMidMonth_thenOnlyDaysUntilEnd() {
        UserId id = givenUser(new EmploymentPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 10, 15)),
                weekdays(null, 8d));

        assertThat(adapter.expectedWorkingDays(id, YearMonth.of(2026, 10)))
                .hasSize(11)
                .allMatch(date -> !date.isAfter(LocalDate.of(2026, 10, 15)));
    }

    @Test
    void expectedWorkingHours_whenNoRegularWorkingTimes_thenEmpty() {
        UserId id = givenUser(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null));

        assertThat(adapter.expectedWorkingHours(id, YearMonth.of(2026, 10))).isEmpty();
    }

    private UserId givenUser(EmploymentPeriod employmentPeriod, ZepRegularWorkingTimes... regularWorkingTimes) {
        UserId id = UserId.of(Instancio.create(UUID.class));
        ZepUsername username = Instancio.create(ZepUsername.class);
        when(userRepository.findById(id)).thenReturn(Optional.of(user(id, username, new EmploymentPeriods(employmentPeriod))));
        when(regularWorkingTimesService.getRegularWorkingTimesByUsername(username.value()))
                .thenReturn(List.of(regularWorkingTimes));
        return id;
    }

    private static ZepRegularWorkingTimes weekdays(LocalDateTime start, double hours) {
        return ZepRegularWorkingTimes.builder().startDate(start)
                .monday(hours).tuesday(hours).wednesday(hours).thursday(hours).friday(hours)
                .saturday(0d).sunday(0d).build();
    }

    private User user(UserId id, ZepUsername username, EmploymentPeriods employmentPeriods) {
        return Instancio.of(User.class)
                .set(field(User::id), id)
                .set(field(User::zepUsername), username)
                .set(field(User::employmentPeriods), employmentPeriods)
                .set(field(User::roles), Set.of(Role.EMPLOYEE))
                .create();
    }
}
