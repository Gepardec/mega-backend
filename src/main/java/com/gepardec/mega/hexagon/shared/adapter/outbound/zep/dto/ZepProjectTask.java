package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public record ZepProjectTask(
        Integer id,
        String name,
        Integer projectId) {

    @JsonCreator
    public ZepProjectTask(Builder builder) {
        this(builder.id, builder.name, builder.projectId);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Builder {

        @JsonProperty
        private Integer id;

        @JsonProperty
        private String name;

        @JsonProperty("project_id")
        private Integer projectId;
    }
}
