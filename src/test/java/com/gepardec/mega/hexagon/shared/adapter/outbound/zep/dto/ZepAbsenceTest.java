package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ZepAbsenceTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void deserialize_readsAllMappedFieldsAndIgnoresUnknown() throws Exception {
        String json = """
                {
                  "id": 7,
                  "employee_id": "001-duser",
                  "type": "vacation",
                  "start_date": "2026-03-02",
                  "end_date": "2026-03-06",
                  "approved": true,
                  "absence_reason_id": "UB",
                  "some_unknown_field": "ignored"
                }
                """;

        ZepAbsence absence = objectMapper.readValue(json, ZepAbsence.class);

        assertThat(absence).isEqualTo(new ZepAbsence(7, "001-duser", LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 6), true, "UB"));
    }
}
