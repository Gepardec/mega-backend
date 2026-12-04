package com.gepardec.mega.hexagon.worktime.domain.model;

import com.gepardec.mega.hexagon.shared.domain.model.ProjectRef;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookingFixtures.billable;
import static com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookingFixtures.journeyBooking;
import static com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookingFixtures.nonBillable;
import static com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookingFixtures.projectBooking;
import static org.assertj.core.api.Assertions.assertThat;

class WorkTimeEntryTest {

    @Test
    void of_shouldSumBillableAndNonBillableHoursAndKeepReferences() {
        UserRef employee = Instancio.create(UserRef.class);
        ProjectRef project = Instancio.create(ProjectRef.class);

        WorkTimeEntry entry = WorkTimeEntry.of(
                employee,
                project,
                List.of(
                        billable(11, 2.5d),
                        nonBillable(11, 1.5d),
                        billable(11, 3.0d), nonBillable(11, 0.5d)
                ),
                9.0d
        );

        assertThat(entry).isEqualTo(new WorkTimeEntry(employee, project, 5.5d, 2.0d, 9.0d));
    }

    @Test
    void of_shouldHaveZeroHours_whenNoBookingsAreGiven() {
        WorkTimeEntry entry = WorkTimeEntry.of(
                Instancio.create(UserRef.class),
                Instancio.create(ProjectRef.class),
                List.of(),
                0.0d
        );

        assertThat(entry.billableHours()).isZero();
        assertThat(entry.nonBillableHours()).isZero();
    }

    @Test
    void of_shouldUseBookedTimeSpan() {
        LocalDate day = LocalDate.of(2026, 3, 2);

        WorkTimeEntry entry = WorkTimeEntry.of(
                Instancio.create(UserRef.class),
                Instancio.create(ProjectRef.class),
                List.of(
                        projectBooking(11, day.atTime(8, 0), day.atTime(12, 15), true),
                        projectBooking(11, day.atTime(13, 0), day.atTime(15, 0), false)
                ),
                6.25d
        );

        assertThat(entry.billableHours()).isEqualTo(4.25d);
        assertThat(entry.nonBillableHours()).isEqualTo(2.0d);
    }

    @Test
    void of_shouldCountBookingEndingAtMidnightUntilMidnight() {
        LocalDate day = LocalDate.of(2026, 3, 2);

        WorkTimeEntry entry = WorkTimeEntry.of(
                Instancio.create(UserRef.class),
                Instancio.create(ProjectRef.class),
                List.of(projectBooking(11, day.atTime(18, 0), day.plusDays(1).atStartOfDay(), true)),
                6.0d
        );

        assertThat(entry.billableHours()).isEqualTo(6.0d);
    }

    @Test
    void of_shouldCountJourneyBookings() {
        WorkTimeEntry entry = WorkTimeEntry.of(
                Instancio.create(UserRef.class),
                Instancio.create(ProjectRef.class),
                List.of(journeyBooking(11, 1.5d, true), journeyBooking(11, 0.5d, false)),
                2.0d
        );

        assertThat(entry.billableHours()).isEqualTo(1.5d);
        assertThat(entry.nonBillableHours()).isEqualTo(0.5d);
    }
}
