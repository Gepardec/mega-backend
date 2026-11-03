package com.gepardec.mega.hexagon.worktime.application;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;

class PayrollMonthEvaluationDayTest {

    private static final ZoneId VIENNA = ZoneId.of("Europe/Vienna");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-04T10:00:00Z"), VIENNA);

    @Test
    void of_whenPastMonth_thenLastDayOfMonth() {
        assertThat(PayrollMonthEvaluationDay.of(YearMonth.of(2026, 10), CLOCK)).hasValue(LocalDate.of(2026, 10, 31));
    }

    @Test
    void of_whenCurrentMonth_thenToday() {
        assertThat(PayrollMonthEvaluationDay.of(YearMonth.of(2026, 11), CLOCK)).hasValue(LocalDate.of(2026, 11, 4));
    }

    @Test
    void of_whenFutureMonth_thenNone() {
        assertThat(PayrollMonthEvaluationDay.of(YearMonth.of(2026, 12), CLOCK)).isEmpty();
    }

    @Test
    void of_whenClockZoneIsAlreadyInNextMonth_thenUsesClockZone() {
        Clock lateEvening = Clock.fixed(Instant.parse("2026-10-31T23:30:00Z"), VIENNA);

        assertThat(PayrollMonthEvaluationDay.of(YearMonth.of(2026, 10), lateEvening)).hasValue(LocalDate.of(2026, 10, 31));
        assertThat(PayrollMonthEvaluationDay.of(YearMonth.of(2026, 11), lateEvening)).hasValue(LocalDate.of(2026, 11, 1));
    }
}
