package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record ZepEmploymentPeriod(LocalDateTime startDate, LocalDateTime endDate) {

    @JsonCreator
    public ZepEmploymentPeriod(Builder builder) {
        this(builder.startDate, builder.endDate);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Builder {
        @JsonProperty("start_date")
        private LocalDateTime startDate;
        @JsonProperty("end_date")
        private LocalDateTime endDate;
    }
}
