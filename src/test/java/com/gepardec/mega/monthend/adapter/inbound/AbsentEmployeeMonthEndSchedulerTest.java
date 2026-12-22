package com.gepardec.mega.monthend.adapter.inbound;

import com.gepardec.mega.monthend.application.port.inbound.AbsentEmployeeAutoCompletion;
import com.gepardec.mega.monthend.application.port.inbound.CompleteTasksForAbsentEmployeeCommand;
import com.gepardec.mega.monthend.application.port.inbound.CompleteTasksForAbsentEmployeeUseCase;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.user.application.port.inbound.GetUsersActiveInMonthQuery;
import com.gepardec.mega.user.application.port.inbound.GetUsersActiveInMonthUseCase;
import com.gepardec.mega.user.domain.model.User;
import io.quarkus.scheduler.Scheduled;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AbsentEmployeeMonthEndSchedulerTest {

    @Mock
    CompleteTasksForAbsentEmployeeUseCase completeTasksForAbsentEmployeeUseCase;

    @Mock
    GetUsersActiveInMonthUseCase getUsersActiveInMonthUseCase;

    private static final YearMonth MONTH = YearMonth.of(2026, 3);

    AbsentEmployeeMonthEndScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new AbsentEmployeeMonthEndScheduler(
                completeTasksForAbsentEmployeeUseCase,
                getUsersActiveInMonthUseCase,
                Clock.fixed(Instant.parse("2026-03-31T15:00:00Z"), ZoneOffset.UTC)
        );
    }

    @Test
    void completeTasksForAbsentEmployees_shouldFanOutOverActiveUsers() {
        UserId employeeId = UserId.of(Instancio.create(UUID.class));
        User activeUser = Instancio.of(User.class).set(field(User::id), employeeId).create();
        when(getUsersActiveInMonthUseCase.execute(new GetUsersActiveInMonthQuery(MONTH))).thenReturn(List.of(activeUser));
        when(completeTasksForAbsentEmployeeUseCase.execute(any(CompleteTasksForAbsentEmployeeCommand.class)))
                .thenReturn(Optional.of(new AbsentEmployeeAutoCompletion(employeeId, MONTH)));

        scheduler.completeTasksForAbsentEmployees();

        verify(getUsersActiveInMonthUseCase).execute(new GetUsersActiveInMonthQuery(MONTH));
        verify(completeTasksForAbsentEmployeeUseCase).execute(new CompleteTasksForAbsentEmployeeCommand(employeeId, MONTH));
    }

    @Test
    void completeTasksForAbsentEmployees_shouldRunAtSeventeenHundredOnLastDayOfMonth() throws Exception {
        Scheduled scheduled = AbsentEmployeeMonthEndScheduler.class
                .getDeclaredMethod("completeTasksForAbsentEmployees")
                .getAnnotation(Scheduled.class);

        assertThat(scheduled).isNotNull();
        assertThat(scheduled.cron()).isEqualTo("0 0 17 L * ?");
    }
}
