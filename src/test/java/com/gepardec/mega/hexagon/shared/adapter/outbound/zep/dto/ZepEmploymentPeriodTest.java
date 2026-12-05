package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ZepEmploymentPeriodTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void deserialize_readsAllMappedFieldsAndIgnoresUnknown() throws Exception {
        String json = """
                {
                  "start_date": "2024-01-01T00:00:00",
                  "end_date": "2026-12-31T23:59:00",
                  "some_unknown_field": "ignored"
                }
                """;

        ZepEmploymentPeriod period = objectMapper.readValue(json, ZepEmploymentPeriod.class);

        assertThat(period).isEqualTo(new ZepEmploymentPeriod(LocalDateTime.of(2024, 1, 1, 0, 0), LocalDateTime.of(2026, 12, 31, 23, 59)));
    }
}
