package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record ZepEmployee (
        String username,
        String firstname,
        String lastname,
        ZepSalutation salutation,
        String title,
        String email,
        LocalDate releaseDate,
        String priceGroup,
        ZepLanguage language
) {

        @JsonCreator
        public ZepEmployee(Builder builder) {
                this(
                        builder.username,
                        builder.firstname,
                        builder.lastname,
                        builder.salutation,
                        builder.title,
                        builder.email,
                        builder.releaseDate,
                        builder.priceGroup,
                        builder.language
                );
        }

        @JsonIgnoreProperties(ignoreUnknown = true)
        public static class Builder {
                @JsonProperty
                private String username;
                @JsonProperty
                private String firstname;
                @JsonProperty
                private String lastname;
                @JsonProperty
                private ZepSalutation salutation;
                @JsonProperty
                private String title;
                @JsonProperty
                private String email;

                @JsonProperty("approval_date")
                private LocalDate releaseDate;
                @JsonProperty("price_group")
                private String priceGroup;
                @JsonProperty
                private ZepLanguage language;
        }
}
