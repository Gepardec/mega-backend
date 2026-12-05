package com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PersonioEmployeeDto(
        Attribute<Integer> id,
        @JsonProperty("first_name") Attribute<String> firstName,
        @JsonProperty("last_name") Attribute<String> lastName,
        Attribute<String> email,
        @JsonProperty("dynamic_393528") Attribute<String> personalnummer,
        @JsonProperty("dynamic_10177615") Attribute<String> guildLead,
        @JsonProperty("dynamic_10177735") Attribute<String> internalProjectLead,
        @JsonProperty("dynamic_12159545") Attribute<String> hasCreditCard
) {
}
