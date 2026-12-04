package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

public record ZepMeal(
        Integer id,
        String employeeId,
        OffsetDateTime date,
        boolean breakfast,
        boolean lunch,
        boolean dinner) {

    @JsonCreator
    public ZepMeal(Builder builder) {
        this(builder.id,
             builder.employeeId,
             builder.date,
             builder.breakfast,
             builder.lunch,
             builder.dinner);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Builder {

        @JsonProperty
        private Integer id;
        @JsonProperty("employee_id")
        private String employeeId;
        @JsonProperty
        private OffsetDateTime date;
        @JsonProperty
        private boolean breakfast;
        @JsonProperty
        private boolean lunch;
        @JsonProperty
        private boolean dinner;
    }
}
