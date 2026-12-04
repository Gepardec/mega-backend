package com.gepardec.mega.hexagon.worktime.domain.model;

import com.gepardec.mega.hexagon.shared.domain.model.ProjectRef;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;

import java.util.List;

public record WorkTimeEntry(
        UserRef employee,
        ProjectRef project,
        double billableHours,
        double nonBillableHours,
        double employeeMonthTotalHours
) {

    public static WorkTimeEntry of(
            UserRef employee,
            ProjectRef project,
            List<WorkTimeBooking> projectBookings,
            double employeeMonthTotalHours
    ) {
        return new WorkTimeEntry(
                employee,
                project,
                hours(projectBookings, true),
                hours(projectBookings, false),
                employeeMonthTotalHours
        );
    }

    private static double hours(List<WorkTimeBooking> bookings, boolean billable) {
        return bookings.stream()
                .filter(booking -> booking.billable() == billable)
                .mapToDouble(WorkTimeBooking::durationInHours)
                .sum();
    }
}
