package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record ZepAbsence (
    Integer id,
    String employeeId,
    LocalDate startDate,
    LocalDate endDate,
    boolean approved,
    String absenceReason) {

    @JsonCreator
    public ZepAbsence(Builder builder) {
        this(builder.id,
             builder.employeeId,
             builder.startDate,
             builder.endDate,
             builder.approved,
             builder.absenceReason);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Builder {

        @JsonProperty
        private Integer id;
        @JsonProperty("employee_id")
        private String employeeId;
        @JsonProperty
        private String type;
        @JsonProperty("start_date")

        private LocalDate startDate;
        @JsonProperty("end_date")

        private LocalDate endDate;
        @JsonProperty
        private boolean approved;
        @JsonProperty("absence_reason_id")
        private String absenceReason;
    }
}
