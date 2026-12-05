package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ZepAttendance(
        Integer id,
        LocalDate date,
        LocalTime from,
        LocalTime to,
        @JsonProperty("employee_id") String employeeId,
        @JsonProperty("project_id") Integer projectId,
        @JsonProperty("project_task_id") Integer projectTaskId,
        Double duration,
        Boolean billable,
        @JsonProperty("work_location_id") String workLocation,
        @JsonProperty("work_location_is_project_relevant") Boolean workLocationIsProjectRelevant,
        @JsonProperty("activity_id") String activity,
        @JsonProperty("vehicle_id") String vehicle,
        @JsonProperty("direction_of_travel") ZepAttendanceDirectionOfTravel directionOfTravel,
        String start,
        String destination,
        String note
) {
}
