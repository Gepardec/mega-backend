package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record ZepProject(
        Integer id,
        String name,
        LocalDateTime startDate,
        LocalDateTime endDate,
        ZepBillingType billingType,
        String customerId
) {

    @JsonCreator
    public ZepProject(Builder builder) {
        this(
                builder.id,
                builder.name,
                builder.startDate,
                builder.endDate,
                builder.billingType,
                builder.customerId
        );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Builder {
        @JsonProperty
        private Integer id;
        @JsonProperty
        private String name;

        @JsonProperty("start_date")
        private LocalDateTime startDate;

        @JsonProperty("end_date")
        private LocalDateTime endDate;
        @JsonProperty("default_billability")
        private ZepBillingType billingType;

        @JsonProperty("customer_id")
        private String customerId;

        private Builder() {
        }
    }
}
