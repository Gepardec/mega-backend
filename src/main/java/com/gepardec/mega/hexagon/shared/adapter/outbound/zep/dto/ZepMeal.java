package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.OffsetDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ZepMeal(
        Integer id,
        @JsonProperty("employee_id") String employeeId,
        OffsetDateTime date,
        boolean breakfast,
        boolean lunch,
        boolean dinner) {
}
