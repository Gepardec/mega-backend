package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepAttendanceRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepAttendance;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.YearMonth;
import java.util.List;

@ApplicationScoped
public class ZepAttendanceAdapter implements ZepAttendancePort {
    private final ZepAttendanceRestClient zepAttendanceRestClient;
    private final ZepAttendanceMapper mapper;

    @Inject
    public ZepAttendanceAdapter(@RestClient ZepAttendanceRestClient zepAttendanceRestClient, ZepAttendanceMapper mapper) {
        this.zepAttendanceRestClient = zepAttendanceRestClient;
        this.mapper = mapper;
    }

    @Override
    public WorkTimeBookings fetchBookings(ZepUsername zepUsername, YearMonth month) {
        return fetchBookingsAsync(zepUsername, month).await().indefinitely();
    }

    @Override
    public Uni<WorkTimeBookings> fetchBookingsAsync(ZepUsername zepUsername, YearMonth month) {
        String startDate = month.atDay(1).toString();
        String endDate = month.atEndOfMonth().toString();
        return ZepPaging.fetchAll(
                        page -> zepAttendanceRestClient.getAttendance(startDate, endDate, zepUsername.value(), page),
                        "attendances")
                .map(this::toBookings);
    }

    private WorkTimeBookings toBookings(List<ZepAttendance> attendances) {
        return new WorkTimeBookings(attendances.stream().map(mapper::toDomain).toList());
    }
}
