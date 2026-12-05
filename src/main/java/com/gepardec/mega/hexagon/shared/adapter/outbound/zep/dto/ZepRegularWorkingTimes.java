package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ZepRegularWorkingTimes(
        @JsonProperty("start_date") LocalDateTime startDate,
        Double monday,
        Double tuesday,
        Double wednesday,
        Double thursday,
        Double friday,
        Double saturday,
        Double sunday) {
}
