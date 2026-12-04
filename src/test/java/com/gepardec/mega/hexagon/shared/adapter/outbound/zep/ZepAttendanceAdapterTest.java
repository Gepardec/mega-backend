package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.zep.rest.dto.ZepAttendance;
import com.gepardec.mega.zep.rest.service.AttendanceService;
import io.smallrye.mutiny.Uni;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepAttendanceAdapterTest {

    private static final ZepUsername ADA = ZepUsername.of("ada");
    private static final YearMonth MONTH = YearMonth.of(2026, 5);

    @Mock
    private AttendanceService attendanceService;

    private ZepAttendanceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ZepAttendanceAdapter(attendanceService, Mappers.getMapper(ZepAttendanceMapper.class));
    }

    @Test
    void fetchBookings_mapsAttendancesOfTheEmployee() {
        when(attendanceService.getAttendanceForUserAndMonth("ada", MONTH)).thenReturn(List.of(
                attendance(LocalTime.of(8, 0), LocalTime.of(12, 15)),
                attendance(LocalTime.of(13, 0), LocalTime.of(15, 0))
        ));

        WorkTimeBookings bookings = adapter.fetchBookings(ADA, MONTH);

        assertThat(bookings.values()).extracting(WorkTimeBooking::durationInHours).containsExactly(4.25d, 2d);
    }

    @Test
    void fetchBookings_countsBookingEndingAtMidnightUntilMidnight() {
        when(attendanceService.getAttendanceForUserAndMonth("ada", MONTH)).thenReturn(List.of(
                attendance(LocalTime.of(18, 0), LocalTime.MIDNIGHT)
        ));

        WorkTimeBookings bookings = adapter.fetchBookings(ADA, MONTH);

        assertThat(bookings.values()).extracting(WorkTimeBooking::durationInHours).containsExactly(6d);
    }

    @Test
    void fetchBookings_yieldsNoBookingsWhenEmployeeHasNoAttendances() {
        when(attendanceService.getAttendanceForUserAndMonth("ada", MONTH)).thenReturn(List.of());

        assertThat(adapter.fetchBookings(ADA, MONTH).isEmpty()).isTrue();
    }

    @Test
    void fetchBookingsAsync_mapsAttendancesOfTheEmployee() {
        when(attendanceService.getAttendanceForUserAndMonthAsync("ada", MONTH)).thenReturn(Uni.createFrom().item(List.of(
                attendance(LocalTime.of(8, 0), LocalTime.of(12, 15)),
                attendance(LocalTime.of(13, 0), LocalTime.of(15, 0))
        )));

        WorkTimeBookings bookings = adapter.fetchBookingsAsync(ADA, MONTH).await().indefinitely();

        assertThat(bookings.values()).extracting(WorkTimeBooking::durationInHours).containsExactly(4.25d, 2d);
    }

    @Test
    void fetchBookingsAsync_countsBookingEndingAtMidnightUntilMidnight() {
        when(attendanceService.getAttendanceForUserAndMonthAsync("ada", MONTH)).thenReturn(Uni.createFrom().item(List.of(
                attendance(LocalTime.of(18, 0), LocalTime.MIDNIGHT)
        )));

        WorkTimeBookings bookings = adapter.fetchBookingsAsync(ADA, MONTH).await().indefinitely();

        assertThat(bookings.values()).extracting(WorkTimeBooking::durationInHours).containsExactly(6d);
    }

    private ZepAttendance attendance(LocalTime from, LocalTime to) {
        return Instancio.of(ZepAttendance.class)
                .set(field(ZepAttendance::activity), "BEARBEITEN")
                .set(field(ZepAttendance::date), LocalDate.of(2026, 5, 4))
                .set(field(ZepAttendance::from), from)
                .set(field(ZepAttendance::to), to)
                .create();
    }
}
