package com.gepardec.mega.hexagon.worktime.application.port.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
import io.smallrye.mutiny.Uni;

import java.time.YearMonth;

public interface ZepAttendancePort {

    WorkTimeBookings fetchBookings(ZepUsername zepUsername, YearMonth month);

    /**
     * Same result as {@link #fetchBookings}, for callers that fan out over many employees.
     */
    Uni<WorkTimeBookings> fetchBookingsAsync(ZepUsername zepUsername, YearMonth month);
}
