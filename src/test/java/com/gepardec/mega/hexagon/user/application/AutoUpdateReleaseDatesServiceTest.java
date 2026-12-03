package com.gepardec.mega.hexagon.user.application;

import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.hexagon.monthend.domain.port.outbound.MonthEndTaskRepository;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.shared.domain.model.FullName;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectId;
import com.gepardec.mega.hexagon.shared.domain.model.Role;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.application.port.inbound.AutoUpdateReleaseDatesResult;
import com.gepardec.mega.hexagon.user.application.port.outbound.ZepEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import io.smallrye.mutiny.Uni;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AutoUpdateReleaseDatesServiceTest {

    @Mock
    UserRepository userRepository;

    @Mock
    ZepEmployeePort zepEmployeePort;

    @Mock
    MonthEndTaskRepository monthEndTaskRepository;

    @Mock
    ReleaseDatePersister releaseDatePersister;

    AutoUpdateReleaseDatesService service;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(Instant.parse("2026-05-19T08:00:00Z"), ZoneOffset.UTC);
        service = new AutoUpdateReleaseDatesService(
                userRepository,
                zepEmployeePort,
                monthEndTaskRepository,
                releaseDatePersister,
                clock
        );
    }

    @Test
    void autoUpdate_shouldComputePreviousPayrollMonthAndProcessEmployeesIndependently() {
        YearMonth payrollMonth = YearMonth.of(2026, 4);
        LocalDate releaseDate = LocalDate.of(2026, 4, 30);

        User successfulUser = user("success", LocalDate.of(2025, 1, 1), null);
        User failingUser = user("failure", LocalDate.of(2025, 1, 1), null);
        User inactiveUser = user("inactive", LocalDate.of(2024, 1, 1), LocalDate.of(2026, 3, 31));

        when(userRepository.findAll()).thenReturn(List.of(successfulUser, failingUser, inactiveUser));
        when(monthEndTaskRepository.findByMonth(payrollMonth))
                .thenReturn(doneTasks(payrollMonth, successfulUser, failingUser, inactiveUser));
        when(zepEmployeePort.updateReleaseDate(successfulUser.zepUsername(), releaseDate))
                .thenReturn(Uni.createFrom().voidItem());
        when(zepEmployeePort.updateReleaseDate(failingUser.zepUsername(), releaseDate))
                .thenReturn(Uni.createFrom().failure(new RuntimeException("zep write failed")));

        AutoUpdateReleaseDatesResult result = service.autoUpdate();

        assertThat(result.payrollMonth()).isEqualTo(payrollMonth);
        assertThat(result.releaseDate()).isEqualTo(releaseDate);
        assertThat(result.updatedUserIds()).containsExactly(successfulUser.id());
        assertThat(result.failedUserIds()).containsExactly(failingUser.id());

        verify(releaseDatePersister).save(successfulUser.withReleaseDate(releaseDate));
    }

    @Test
    void autoUpdate_shouldMarkEmployeeAsFailedWhenLocalPersistenceFailsAfterSuccessfulZepUpdate() {
        YearMonth payrollMonth = YearMonth.of(2026, 4);
        LocalDate releaseDate = LocalDate.of(2026, 4, 30);

        User localFailUser = user("local-fail", LocalDate.of(2025, 1, 1), null);
        User persistedUser = user("persisted", LocalDate.of(2025, 1, 1), null);

        when(userRepository.findAll()).thenReturn(List.of(localFailUser, persistedUser));
        when(monthEndTaskRepository.findByMonth(payrollMonth))
                .thenReturn(doneTasks(payrollMonth, localFailUser, persistedUser));
        when(zepEmployeePort.updateReleaseDate(localFailUser.zepUsername(), releaseDate))
                .thenReturn(Uni.createFrom().voidItem());
        when(zepEmployeePort.updateReleaseDate(persistedUser.zepUsername(), releaseDate))
                .thenReturn(Uni.createFrom().voidItem());

        doAnswer(invocation -> {
            User user = invocation.getArgument(0);
            if (user.id().equals(localFailUser.id())) {
                throw new RuntimeException("db error");
            }
            return null;
        }).when(releaseDatePersister).save(any());

        AutoUpdateReleaseDatesResult result = service.autoUpdate();

        assertThat(result.updatedUserIds()).containsExactly(persistedUser.id());
        assertThat(result.failedUserIds()).containsExactly(localFailUser.id());
    }

    @Test
    void autoUpdate_shouldSkipEmployeeWhoseReleaseDateIsAlreadySetForPayrollMonth() {
        YearMonth payrollMonth = YearMonth.of(2026, 4);
        LocalDate releaseDate = LocalDate.of(2026, 4, 30);

        User alreadyUpdatedUser = user("already-updated", LocalDate.of(2025, 1, 1), null)
                .withReleaseDate(releaseDate);

        when(userRepository.findAll()).thenReturn(List.of(alreadyUpdatedUser));
        when(monthEndTaskRepository.findByMonth(payrollMonth))
                .thenReturn(doneTasks(payrollMonth, alreadyUpdatedUser));

        AutoUpdateReleaseDatesResult result = service.autoUpdate();

        assertThat(result.updatedUserIds()).isEmpty();
        assertThat(result.failedUserIds()).isEmpty();
        verifyNoInteractions(zepEmployeePort);
    }

    @Test
    void autoUpdate_shouldSkipEmployeeWithOpenMonthEndTask() {
        YearMonth payrollMonth = YearMonth.of(2026, 4);
        User openTaskUser = user("open-task", LocalDate.of(2025, 1, 1), null);

        when(userRepository.findAll()).thenReturn(List.of(openTaskUser));
        when(monthEndTaskRepository.findByMonth(payrollMonth)).thenReturn(List.of(
                timeCheck(payrollMonth, openTaskUser)));

        AutoUpdateReleaseDatesResult result = service.autoUpdate();

        assertThat(result.updatedUserIds()).isEmpty();
        assertThat(result.failedUserIds()).isEmpty();
        verifyNoInteractions(zepEmployeePort);
    }

    private static List<MonthEndTask> doneTasks(YearMonth month, User... users) {
        return Arrays.stream(users)
                .map(user -> timeCheck(month, user).complete(user.id()))
                .toList();
    }

    private static MonthEndTask timeCheck(YearMonth month, User user) {
        return MonthEndTask.create(MonthEndTaskId.generate(), month, MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                ProjectId.generate(), user.id(), Set.of(user.id()));
    }

    private User user(String username, LocalDate startDate, LocalDate endDate) {
        return new User(
                UserId.generate(),
                Email.of(username + "@example.com"),
                FullName.of("Test", "User"),
                ZepUsername.of(username),
                null,
                new EmploymentPeriods(new EmploymentPeriod(startDate, endDate)),
                Set.of(Role.EMPLOYEE)
        );
    }
}
