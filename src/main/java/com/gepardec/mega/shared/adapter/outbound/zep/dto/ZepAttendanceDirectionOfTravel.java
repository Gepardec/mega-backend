package com.gepardec.mega.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ZepAttendanceDirectionOfTravel(
        String id,
        String name
) {
}
