package com.gepardec.mega.hexagon.worktime.domain.model;

import com.gepardec.mega.hexagon.shared.domain.model.ProjectRef;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public record WorkTimeReport(YearMonth payrollMonth, List<WorkTimeEntry> entries) {

    private static final Comparator<WorkTimeEntry> ENTRY_ORDER = Comparator
            .comparing((WorkTimeEntry entry) -> entry.employee().fullName().displayName(), Comparator.nullsFirst(Comparator.naturalOrder()))
            .thenComparing(entry -> entry.project().name())
            .thenComparing(entry -> entry.employee().id().value())
            .thenComparing(entry -> entry.project().id().value());

    public static WorkTimeReport empty(YearMonth payrollMonth) {
        return new WorkTimeReport(payrollMonth, List.of());
    }

    /**
     * Builds one entry per employee and resolved project. Bookings on projects missing from
     * {@code projectsByZepId} produce no entry but still count towards the employee's month total.
     * Entries are ordered by employee display name, project name, employee id, project id.
     */
    public static WorkTimeReport assemble(
            YearMonth payrollMonth,
            Map<UserRef, WorkTimeBookings> bookingsByEmployee,
            Map<Integer, ProjectRef> projectsByZepId
    ) {
        List<WorkTimeEntry> entries = bookingsByEmployee.entrySet().stream()
                .flatMap(entry -> entriesForEmployee(entry.getKey(), entry.getValue(), projectsByZepId).stream())
                .sorted(ENTRY_ORDER)
                .toList();
        return new WorkTimeReport(payrollMonth, entries);
    }

    private static List<WorkTimeEntry> entriesForEmployee(
            UserRef employee,
            WorkTimeBookings bookings,
            Map<Integer, ProjectRef> projectsByZepId
    ) {
        List<WorkTimeBooking> projectBookings = bookings.values().stream()
                .filter(booking -> booking.projectZepId() != null)
                .toList();
        double employeeMonthTotalHours = projectBookings.stream()
                .mapToDouble(WorkTimeBooking::durationInHours)
                .sum();

        return projectBookings.stream()
                .collect(Collectors.groupingBy(WorkTimeBooking::projectZepId))
                .entrySet().stream()
                .flatMap(entry -> Optional.ofNullable(projectsByZepId.get(entry.getKey()))
                        .map(project -> WorkTimeEntry.of(employee, project, entry.getValue(), employeeMonthTotalHours))
                        .stream())
                .toList();
    }
}
