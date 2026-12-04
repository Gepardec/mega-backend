package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepAttendanceRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepAttendance;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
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
    private static final String MONTH_START = "2026-05-01";
    private static final String MONTH_END = "2026-05-31";

    @Mock
    private ZepAttendanceRestClient zepAttendanceRestClient;

    private ZepAttendanceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ZepAttendanceAdapter(zepAttendanceRestClient, Mappers.getMapper(ZepAttendanceMapper.class));
    }

    @Test
    void fetchBookings_mapsAttendancesOfTheEmployee() {
        when(zepAttendanceRestClient.getAttendance(MONTH_START, MONTH_END, "ada", 1)).thenReturn(lastPage(
                attendance(LocalTime.of(8, 0), LocalTime.of(12, 15)),
                attendance(LocalTime.of(13, 0), LocalTime.of(15, 0))
        ));

        WorkTimeBookings bookings = adapter.fetchBookings(ADA, MONTH);

        assertThat(bookings.values()).extracting(WorkTimeBooking::durationInHours).containsExactly(4.25d, 2d);
    }

    @Test
    void fetchBookings_whenSeveralPages_thenBookingsOfAllPagesInOrder() {
        when(zepAttendanceRestClient.getAttendance(MONTH_START, MONTH_END, "ada", 1)).thenReturn(pageWithNext(
                attendance(LocalTime.of(8, 0), LocalTime.of(9, 0))
        ));
        when(zepAttendanceRestClient.getAttendance(MONTH_START, MONTH_END, "ada", 2)).thenReturn(lastPage(
                attendance(LocalTime.of(10, 0), LocalTime.of(12, 0))
        ));

        WorkTimeBookings bookings = adapter.fetchBookings(ADA, MONTH);

        assertThat(bookings.values()).extracting(WorkTimeBooking::durationInHours).containsExactly(1d, 2d);
    }

    @Test
    void fetchBookings_countsBookingEndingAtMidnightUntilMidnight() {
        when(zepAttendanceRestClient.getAttendance(MONTH_START, MONTH_END, "ada", 1)).thenReturn(lastPage(
                attendance(LocalTime.of(18, 0), LocalTime.MIDNIGHT)
        ));

        WorkTimeBookings bookings = adapter.fetchBookings(ADA, MONTH);

        assertThat(bookings.values()).extracting(WorkTimeBooking::durationInHours).containsExactly(6d);
    }

    @Test
    void fetchBookings_yieldsNoBookingsWhenEmployeeHasNoAttendances() {
        when(zepAttendanceRestClient.getAttendance(MONTH_START, MONTH_END, "ada", 1)).thenReturn(lastPage());

        assertThat(adapter.fetchBookings(ADA, MONTH).isEmpty()).isTrue();
    }

    @Test
    void fetchBookingsAsync_mapsAttendancesOfTheEmployee() {
        when(zepAttendanceRestClient.getAttendance(MONTH_START, MONTH_END, "ada", 1)).thenReturn(lastPage(
                attendance(LocalTime.of(8, 0), LocalTime.of(12, 15)),
                attendance(LocalTime.of(13, 0), LocalTime.of(15, 0))
        ));

        WorkTimeBookings bookings = adapter.fetchBookingsAsync(ADA, MONTH).await().indefinitely();

        assertThat(bookings.values()).extracting(WorkTimeBooking::durationInHours).containsExactly(4.25d, 2d);
    }

    @Test
    void fetchBookingsAsync_countsBookingEndingAtMidnightUntilMidnight() {
        when(zepAttendanceRestClient.getAttendance(MONTH_START, MONTH_END, "ada", 1)).thenReturn(lastPage(
                attendance(LocalTime.of(18, 0), LocalTime.MIDNIGHT)
        ));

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

    private static Uni<ZepResponse<List<ZepAttendance>>> pageWithNext(ZepAttendance... attendances) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(attendances), new ZepResponse.Links(null, "next")));
    }

    private static Uni<ZepResponse<List<ZepAttendance>>> lastPage(ZepAttendance... attendances) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(attendances), new ZepResponse.Links(null, null)));
    }
}
