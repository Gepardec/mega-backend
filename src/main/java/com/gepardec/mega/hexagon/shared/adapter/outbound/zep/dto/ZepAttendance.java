package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;
import java.time.LocalTime;

public record ZepAttendance(
        Integer id,
        LocalDate date,
        LocalTime from,
        LocalTime to,
        String employeeId,
        Integer projectId,
        Integer projectTaskId,
        Double duration,
        Boolean billable,
        String workLocation,
        Boolean workLocationIsProjectRelevant,
        String activity,
        String vehicle,
        ZepAttendanceDirectionOfTravel directionOfTravel,
        String start,
        String destination,
        String note
) {

    @JsonCreator
    public ZepAttendance(Builder builder) {
        this(builder.id,
                builder.date,
                builder.from,
                builder.to,
                builder.employeeId,
                builder.projectId,
                builder.projectTaskId,
                builder.duration,
                builder.billable,
                builder.workLocation,
                builder.workLocationIsProjectRelevant,
                builder.activity,
                builder.vehicle,
                builder.directionOfTravel,
                builder.start,
                builder.destination,
                builder.note
        );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Builder {
        @JsonProperty
        private Integer id;
        @JsonProperty
        private LocalDate date;
        @JsonProperty
        private LocalTime from;
        @JsonProperty
        private LocalTime to;
        @JsonProperty("employee_id")
        private String employeeId;
        @JsonProperty("project_id")
        private Integer projectId;
        @JsonProperty("project_task_id")
        private Integer projectTaskId;
        @JsonProperty("duration")
        private Double duration;
        @JsonProperty("billable")
        private Boolean billable;

        @JsonProperty("work_location_id")
        private String workLocation;

        @JsonProperty("work_location_is_project_relevant")
        private Boolean workLocationIsProjectRelevant;

        @JsonProperty("activity_id")
        private String activity;

        @JsonProperty("vehicle_id")
        private String vehicle;

        @JsonProperty("direction_of_travel")
        private ZepAttendanceDirectionOfTravel directionOfTravel;

        @JsonProperty("start")
        private String start;

        @JsonProperty("destination")
        private String destination;

        @JsonProperty("note")
        private String note;
    }
}
