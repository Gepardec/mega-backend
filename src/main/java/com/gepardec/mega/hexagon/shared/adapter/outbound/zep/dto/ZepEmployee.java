package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ZepEmployee(
        String username,
        String firstname,
        String lastname,
        ZepSalutation salutation,
        String title,
        String email,
        @JsonProperty("approval_date") LocalDate releaseDate,
        @JsonProperty("price_group") String priceGroup,
        ZepLanguage language
) {
}
