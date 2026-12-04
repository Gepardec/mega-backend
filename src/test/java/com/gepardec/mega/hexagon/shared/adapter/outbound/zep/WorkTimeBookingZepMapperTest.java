package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.worktime.domain.model.JourneyBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.JourneyDirection;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.Task;
import com.gepardec.mega.hexagon.worktime.domain.model.Vehicle;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkingLocation;
import com.gepardec.mega.zep.ZepServiceException;
import com.gepardec.mega.zep.rest.dto.ZepAttendance;
import com.gepardec.mega.zep.rest.dto.ZepAttendanceDirectionOfTravel;
import org.assertj.core.api.ThrowableAssert;
import org.instancio.Instancio;
import org.instancio.InstancioApi;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;

class WorkTimeBookingZepMapperTest {
    private final WorkTimeBookingZepMapper mapper = Mappers.getMapper(WorkTimeBookingZepMapper.class);

    @Test
    void toDomain_mapsProjectBooking() {
        var booking = (ProjectBooking) mapper.toDomain(projectAttendance()
                .set(field(ZepAttendance::date), LocalDate.of(2026, 5, 4))
                .set(field(ZepAttendance::from), LocalTime.of(8, 0))
                .set(field(ZepAttendance::to), LocalTime.of(9, 0))
                .set(field(ZepAttendance::workLocation), "A")
                .set(field(ZepAttendance::workLocationIsProjectRelevant), true)
                .set(field(ZepAttendance::projectTaskId), 233)
                .create());

        assertThat(booking.from()).isEqualTo(LocalDate.of(2026, 5, 4).atTime(8, 0));
        assertThat(booking.to()).isEqualTo(LocalDate.of(2026, 5, 4).atTime(9, 0));
        assertThat(booking.task()).isEqualTo(Task.BEARBEITEN);
        assertThat(booking.workingLocation()).isEqualTo(WorkingLocation.A);
        assertThat(booking.workLocationProjectRelevant()).isTrue();
        assertThat(booking.process()).isEqualTo("233");
    }

    @Test
    void toDomain_mapsJourneyAndDefaultsOptionalValues() {
        var booking = mapper.toDomain(journeyAttendance().set(field(ZepAttendance::workLocation), null).create());

        assertThat(booking).isInstanceOf(JourneyBooking.class);
        assertThat(((JourneyBooking) booking).direction()).isEqualTo(JourneyDirection.TO);
        assertThat(((JourneyBooking) booking).vehicle()).isEqualTo(Vehicle.CAR_ACTIVE);
        assertThat(booking.workingLocation()).isEqualTo(WorkingLocation.MAIN);
    }

    @Test
    void toDomain_mapsExplicitJourneyDirection() {
        var booking = (JourneyBooking) mapper.toDomain(journeyAttendance()
                .set(field(ZepAttendance::directionOfTravel), new ZepAttendanceDirectionOfTravel("2", "Back"))
                .create());

        assertThat(booking.direction()).isEqualTo(JourneyDirection.BACK);
    }

    @Test
    void toDomain_mapsBookingEndingAtMidnightToStartOfNextDay() {
        var booking = mapper.toDomain(projectAttendance()
                .set(field(ZepAttendance::date), LocalDate.of(2026, 5, 4))
                .set(field(ZepAttendance::from), LocalTime.of(18, 0))
                .set(field(ZepAttendance::to), LocalTime.MIDNIGHT)
                .create());

        assertThat(booking.to()).isEqualTo(LocalDate.of(2026, 5, 5).atStartOfDay());
        assertThat(booking.date()).isEqualTo(LocalDate.of(2026, 5, 4));
        assertThat(booking.durationInHours()).isEqualTo(6d);
    }

    @Test
    void toDomain_carriesOverBillableFlagAndNote() {
        var project = mapper.toDomain(projectAttendance()
                .set(field(ZepAttendance::billable), true).set(field(ZepAttendance::note), "Intern - JFX").create());
        var journey = mapper.toDomain(journeyAttendance()
                .set(field(ZepAttendance::billable), true).set(field(ZepAttendance::note), "Intern - JFX").create());

        assertThat(project.billable()).isTrue();
        assertThat(project.note()).isEqualTo("Intern - JFX");
        assertThat(journey.billable()).isTrue();
        assertThat(journey.note()).isEqualTo("Intern - JFX");
    }

    @Test
    void toDomain_treatsMissingBillableFlagAsNotBillable() {
        var project = mapper.toDomain(projectAttendance().set(field(ZepAttendance::billable), null).create());
        var journey = mapper.toDomain(journeyAttendance().set(field(ZepAttendance::billable), null).create());

        assertThat(project.billable()).isFalse();
        assertThat(journey.billable()).isFalse();
    }

    @Test
    void toDomain_yieldsBookingWithoutNoteWhenNoteIsMissing() {
        var project = mapper.toDomain(projectAttendance().set(field(ZepAttendance::note), null).create());
        var journey = mapper.toDomain(journeyAttendance().set(field(ZepAttendance::note), null).create());

        assertThat(project.note()).isNull();
        assertThat(journey.note()).isNull();
    }

    @Test
    void toDomain_carriesOverProjectIdAsProjectReference() {
        var project = mapper.toDomain(projectAttendance().set(field(ZepAttendance::projectId), 42).create());
        var journey = mapper.toDomain(journeyAttendance().set(field(ZepAttendance::projectId), 42).create());

        assertThat(project.projectZepId()).isEqualTo(42);
        assertThat(journey.projectZepId()).isEqualTo(42);
    }

    @Test
    void toDomain_yieldsBookingWithoutProjectReferenceWhenProjectIdIsMissing() {
        var project = mapper.toDomain(projectAttendance().set(field(ZepAttendance::projectId), null).create());
        var journey = mapper.toDomain(journeyAttendance().set(field(ZepAttendance::projectId), null).create());

        assertThat(project.projectZepId()).isNull();
        assertThat(journey.projectZepId()).isNull();
    }

    @Test
    void toDomain_carriesOverStartAndDestinationUnchanged() {
        var journey = (JourneyBooking) mapper.toDomain(journeyAttendance()
                .set(field(ZepAttendance::start), "Wien Hbf").set(field(ZepAttendance::destination), "Linz").create());

        assertThat(journey.start()).isEqualTo("Wien Hbf");
        assertThat(journey.destination()).isEqualTo("Linz");
    }

    @Test
    void toDomain_yieldsJourneyWithoutStartAndDestinationWhenMissing() {
        var journey = (JourneyBooking) mapper.toDomain(journeyAttendance()
                .set(field(ZepAttendance::start), null).set(field(ZepAttendance::destination), null).create());

        assertThat(journey.start()).isNull();
        assertThat(journey.destination()).isNull();
    }

    @Test
    void toDomain_rejectsUnknownRequiredValues() {
        ThrowableAssert.ThrowingCallable unknownActivity = () -> mapper.toDomain(projectAttendance().set(field(ZepAttendance::activity), "UNKNOWN").create());
        assertThatThrownBy(unknownActivity).isInstanceOf(ZepServiceException.class);

        ThrowableAssert.ThrowingCallable unknownVehicle = () -> mapper.toDomain(journeyAttendance().set(field(ZepAttendance::vehicle), "bike").create());
        assertThatThrownBy(unknownVehicle).isInstanceOf(ZepServiceException.class);
    }

    private InstancioApi<ZepAttendance> projectAttendance() {
        return Instancio.of(ZepAttendance.class)
                .set(field(ZepAttendance::activity), "BEARBEITEN");
    }

    // a random direction id is rejected by the mapping, so journeys default to "no direction"
    private InstancioApi<ZepAttendance> journeyAttendance() {
        return Instancio.of(ZepAttendance.class)
                .set(field(ZepAttendance::activity), "REISEN")
                .set(field(ZepAttendance::vehicle), "Auto")
                .set(field(ZepAttendance::directionOfTravel), null);
    }
}
