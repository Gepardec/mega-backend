package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ZepEmployeeTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void deserialize_readsAllMappedFieldsAndIgnoresUnknown() throws Exception {
        String json = """
                {
                  "username": "001-duser",
                  "firstname": "Dora",
                  "lastname": "User",
                  "salutation": {"name": "Frau", "some_unknown_field": 1},
                  "title": "Dr.",
                  "email": "dora.user@example.com",
                  "approval_date": "2026-01-31",
                  "price_group": "A",
                  "language": {"id": "de"},
                  "some_unknown_field": "ignored"
                }
                """;

        ZepEmployee employee = objectMapper.readValue(json, ZepEmployee.class);

        assertThat(employee).isEqualTo(new ZepEmployee("001-duser", "Dora", "User", new ZepSalutation("Frau"), "Dr.",
                "dora.user@example.com", LocalDate.of(2026, 1, 31), "A", new ZepLanguage("de")));
    }
}
