package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.zep.rest.dto.ZepAttendance;
import com.gepardec.mega.zep.rest.service.AttendanceService;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.YearMonth;
import java.util.List;

@ApplicationScoped
public class ZepAttendanceAdapter implements ZepAttendancePort {
    private final AttendanceService attendanceService;
    private final ZepAttendanceMapper mapper;

    @Inject
    public ZepAttendanceAdapter(AttendanceService attendanceService, ZepAttendanceMapper mapper) {
        this.attendanceService = attendanceService;
        this.mapper = mapper;
    }

    @Override
    public WorkTimeBookings fetchBookings(ZepUsername zepUsername, YearMonth month) {
        return toBookings(attendanceService.getAttendanceForUserAndMonth(zepUsername.value(), month));
    }

    @Override
    public Uni<WorkTimeBookings> fetchBookingsAsync(ZepUsername zepUsername, YearMonth month) {
        return attendanceService.getAttendanceForUserAndMonthAsync(zepUsername.value(), month)
                .map(this::toBookings);
    }

    private WorkTimeBookings toBookings(List<ZepAttendance> attendances) {
        return new WorkTimeBookings(attendances.stream().map(mapper::toDomain).toList());
    }
}
