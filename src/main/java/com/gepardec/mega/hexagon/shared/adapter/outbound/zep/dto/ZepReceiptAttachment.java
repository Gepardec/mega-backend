package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

public record ZepReceiptAttachment (
        String fileContent
) {

    @JsonCreator
    public ZepReceiptAttachment(Builder builder) {
        this (
                builder.fileContent
        );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Builder {
        @JsonProperty("file_contents")
        private String fileContent;

        private Builder() {
        }
    }
}
