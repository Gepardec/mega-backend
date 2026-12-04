package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.worktime.domain.model.JourneyBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.JourneyDirection;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.Task;
import com.gepardec.mega.hexagon.worktime.domain.model.Vehicle;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkingLocation;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepAttendance;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepAttendanceDirectionOfTravel;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ZepAttendanceMapper {
    default WorkTimeBooking toDomain(ZepAttendance attendance) {
        try {
            Task task = toTask(attendance.activity());
            return Task.isJourney(task)
                    ? toJourneyBooking(attendance, task)
                    : toProjectBooking(attendance, task);
        } catch (RuntimeException exception) {
            throw new IllegalStateException("While mapping ZepAttendance to WorkTimeBooking", exception);
        }
    }

    @Mapping(target = "from", source = "attendance", qualifiedByName = "toFrom")
    @Mapping(target = "to", source = "attendance", qualifiedByName = "toTo")
    @Mapping(target = "task", source = "task")
    @Mapping(target = "workingLocation", source = "attendance.workLocation", qualifiedByName = "toWorkingLocation")
    @Mapping(target = "workLocationProjectRelevant", source = "attendance.workLocationIsProjectRelevant")
    @Mapping(target = "billable", source = "attendance.billable", qualifiedByName = "toBillable")
    @Mapping(target = "note", source = "attendance.note")
    @Mapping(target = "projectZepId", source = "attendance.projectId")
    @Mapping(target = "process", source = "attendance.projectTaskId")
    ProjectBooking toProjectBooking(ZepAttendance attendance, Task task);

    @Mapping(target = "from", source = "attendance", qualifiedByName = "toFrom")
    @Mapping(target = "to", source = "attendance", qualifiedByName = "toTo")
    @Mapping(target = "task", source = "task")
    @Mapping(target = "workingLocation", source = "attendance.workLocation", qualifiedByName = "toWorkingLocation")
    @Mapping(target = "workLocationProjectRelevant", source = "attendance.workLocationIsProjectRelevant")
    @Mapping(target = "billable", source = "attendance.billable", qualifiedByName = "toBillable")
    @Mapping(target = "note", source = "attendance.note")
    @Mapping(target = "projectZepId", source = "attendance.projectId")
    @Mapping(target = "direction", source = "attendance.directionOfTravel", qualifiedByName = "toJourneyDirection")
    @Mapping(target = "vehicle", source = "attendance.vehicle", qualifiedByName = "toVehicle")
    JourneyBooking toJourneyBooking(ZepAttendance attendance, Task task);

    default Task toTask(String activity) {
        return Task.fromString(activity)
                .orElseThrow(() -> new IllegalArgumentException("Activity '" + activity + "' is not mapped"));
    }

    @Named("toFrom")
    default LocalDateTime toFrom(ZepAttendance attendance) {
        return LocalDateTime.of(attendance.date(), attendance.from());
    }

    @Named("toTo")
    default LocalDateTime toTo(ZepAttendance attendance) {
        // ZEP returns bookings ending at 24:00 as 00:00 of the same date
        LocalDate toDate = LocalTime.MIDNIGHT.equals(attendance.to())
                ? attendance.date().plusDays(1)
                : attendance.date();
        return LocalDateTime.of(toDate, attendance.to());
    }

    @Named("toWorkingLocation")
    default WorkingLocation toWorkingLocation(String workLocation) {
        return WorkingLocation.fromZepOrt(
                workLocation == null ? WorkingLocation.MAIN.getZepOrt() : workLocation);
    }

    @Named("toBillable")
    default boolean toBillable(Boolean billable) {
        return Boolean.TRUE.equals(billable);
    }

    @Named("toJourneyDirection")
    default JourneyDirection toJourneyDirection(ZepAttendanceDirectionOfTravel direction) {
        if (direction == null) {
            return JourneyDirection.TO;
        }
        return JourneyDirection.fromString(direction.id())
                .orElseThrow(() -> new IllegalArgumentException("Journey direction is not mapped"));
    }

    @Named("toVehicle")
    default Vehicle toVehicle(String vehicle) {
        return Vehicle.forId(vehicle)
                .orElseThrow(() -> new IllegalArgumentException("Vehicle '" + vehicle + "' is not mapped"));
    }
}
