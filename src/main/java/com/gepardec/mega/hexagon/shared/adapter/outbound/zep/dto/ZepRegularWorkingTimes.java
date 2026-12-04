package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

//generate all record fields
public record ZepRegularWorkingTimes (
        LocalDateTime startDate,
        Double monday,
        Double tuesday,
        Double wednesday,
        Double thursday,
        Double friday,
        Double saturday,
        Double sunday) {

        @JsonCreator
        public ZepRegularWorkingTimes(Builder builder) {
                this(
                        builder.startDate,
                        builder.monday,
                        builder.tuesday,
                        builder.wednesday,
                        builder.thursday,
                        builder.friday,
                        builder.saturday,
                        builder.sunday
                );
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Builder {
                @JsonProperty("start_date")
                private LocalDateTime startDate;
                @JsonProperty
                private Double monday;
                @JsonProperty
                private Double tuesday;
                @JsonProperty
                private Double wednesday;
                @JsonProperty
                private Double thursday;
                @JsonProperty
                private Double friday;
                @JsonProperty
                private Double saturday;
                @JsonProperty
                private Double sunday;
        }
}

