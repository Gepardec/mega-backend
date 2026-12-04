package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record ZepEmployeeReleaseDateUpdate(
        String username,
        @JsonProperty("approval_date") LocalDate releaseDate
) {
}
