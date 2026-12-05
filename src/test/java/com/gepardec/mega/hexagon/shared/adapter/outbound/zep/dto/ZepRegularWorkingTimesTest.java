package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ZepRegularWorkingTimesTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void deserialize_readsAllMappedFieldsAndIgnoresUnknown() throws Exception {
        String json = """
                {
                  "start_date": "2024-01-01T00:00:00",
                  "monday": 8.0,
                  "tuesday": 7.5,
                  "wednesday": 6.0,
                  "thursday": 5.5,
                  "friday": 4.0,
                  "saturday": 1.0,
                  "sunday": 0.5,
                  "some_unknown_field": "ignored"
                }
                """;

        ZepRegularWorkingTimes times = objectMapper.readValue(json, ZepRegularWorkingTimes.class);

        assertThat(times).isEqualTo(new ZepRegularWorkingTimes(LocalDateTime.of(2024, 1, 1, 0, 0), 8.0, 7.5, 6.0, 5.5, 4.0, 1.0, 0.5));
    }
}
