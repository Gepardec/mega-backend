package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ZepProjectEmployeeType(int id) {

    @JsonCreator
    public ZepProjectEmployeeType(Builder builder) {
        this(builder.id);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)

    public static final class Builder {
        @JsonProperty
        private int id;
    }
}
