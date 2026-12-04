package com.gepardec.mega.hexagon.worktime.domain.model;

import org.instancio.Instancio;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.instancio.Select.field;

public final class WorkTimeBookingFixtures {

    private static final LocalDate DAY = LocalDate.of(2026, 3, 2);

    private WorkTimeBookingFixtures() {
    }

    public static ProjectBooking billable(Integer projectZepId, double hours) {
        return projectBooking(projectZepId, DAY.atTime(8, 0), DAY.atTime(8, 0).plusMinutes(Math.round(hours * 60)), true);
    }

    public static ProjectBooking nonBillable(Integer projectZepId, double hours) {
        return projectBooking(projectZepId, DAY.atTime(8, 0), DAY.atTime(8, 0).plusMinutes(Math.round(hours * 60)), false);
    }

    public static ProjectBooking projectBooking(Integer projectZepId, LocalDateTime from, LocalDateTime to, boolean billable) {
        return Instancio.of(ProjectBooking.class)
                .set(field(ProjectBooking::projectZepId), projectZepId)
                .set(field(ProjectBooking::from), from)
                .set(field(ProjectBooking::to), to)
                .set(field(ProjectBooking::billable), billable)
                .create();
    }

    public static JourneyBooking journeyBooking(Integer projectZepId, double hours, boolean billable) {
        return Instancio.of(JourneyBooking.class)
                .set(field(JourneyBooking::projectZepId), projectZepId)
                .set(field(JourneyBooking::from), DAY.atTime(8, 0))
                .set(field(JourneyBooking::to), DAY.atTime(8, 0).plusMinutes(Math.round(hours * 60)))
                .set(field(JourneyBooking::billable), billable)
                .create();
    }
}
