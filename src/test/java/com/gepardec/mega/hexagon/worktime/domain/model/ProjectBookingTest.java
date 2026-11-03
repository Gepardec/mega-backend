package com.gepardec.mega.hexagon.worktime.domain.model;

import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;

class ProjectBookingTest {

    @Test
    void isDoctorVisit_whenProcessIsDoctorTask_thenTrue() {
        ProjectBooking booking = booking("233");

        assertThat(booking.isDoctorVisit()).isTrue();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "234", "1233"})
    void isDoctorVisit_whenProcessIsOtherTask_thenFalse(String process) {
        ProjectBooking booking = booking(process);

        assertThat(booking.isDoctorVisit()).isFalse();
    }

    private static ProjectBooking booking(String process) {
        return Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::process), process)
                .create();
    }
}
