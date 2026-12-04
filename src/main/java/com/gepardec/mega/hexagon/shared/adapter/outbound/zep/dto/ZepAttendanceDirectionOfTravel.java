package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public record ZepAttendanceDirectionOfTravel(
        String id,
        String name
) {

    @JsonCreator
    public ZepAttendanceDirectionOfTravel(Builder builder) {
        this(builder.id,
             builder.name
        );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Builder {
        @JsonProperty("id")
        String id;

        @JsonProperty("name")
        String name;
    }
}
