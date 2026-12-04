package com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.Attribute;


public record PersonioEmployeeDto(
        Attribute<Integer> id,
        Attribute<String> firstName,
        Attribute<String> lastName,
        Attribute<String> email,
        Attribute<String> personalnummer,
        Attribute<String> guildLead,
        Attribute<String> internalProjectLead,
        Attribute<String> hasCreditCard
) {

    @JsonCreator
    private PersonioEmployeeDto(Builder builder) {
        this(
                builder.id,
                builder.firstName,
                builder.lastName,
                builder.email,
                builder.personalnummer,
                builder.guildLead,
                builder.internalProjectLead,
                builder.hasCreditCard
        );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class Builder {
        @JsonProperty("id")
        private Attribute<Integer> id;

        @JsonProperty("first_name")
        private Attribute<String> firstName;

        @JsonProperty("last_name")
        private Attribute<String> lastName;

        private Attribute<String> email;


        @JsonProperty("dynamic_393528")
        private Attribute<String> personalnummer;

        @JsonProperty("dynamic_10177615")
        private Attribute<String> guildLead;

        @JsonProperty("dynamic_10177735")
        private Attribute<String> internalProjectLead;

        @JsonProperty("dynamic_12159545")
        private Attribute<String> hasCreditCard;
    }
}
