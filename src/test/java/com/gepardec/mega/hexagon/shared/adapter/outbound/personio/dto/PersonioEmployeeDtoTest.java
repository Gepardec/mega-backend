package com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PersonioEmployeeDtoTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void deserialize_readsAllAttributesAndIgnoresUnknown() throws Exception {
        String json = """
                {
                  "id": {"label": "ID", "value": 17},
                  "first_name": {"label": "First name", "value": "Dora"},
                  "last_name": {"label": "Last name", "value": "User"},
                  "email": {"label": "Email", "value": "dora.user@example.com"},
                  "dynamic_393528": {"label": "Personalnummer", "value": "001"},
                  "dynamic_10177615": {"label": "Guild lead", "value": "Max Lead"},
                  "dynamic_10177735": {"label": "Internal project lead", "value": "Mia Lead"},
                  "dynamic_12159545": {"label": "Credit card", "value": "Yes"},
                  "some_unknown_field": {"label": "x", "value": "ignored"}
                }
                """;

        PersonioEmployeeDto employee = objectMapper.readValue(json, PersonioEmployeeDto.class);

        assertThat(employee.id().getValue()).isEqualTo(17);
        assertThat(employee.firstName().getValue()).isEqualTo("Dora");
        assertThat(employee.lastName().getValue()).isEqualTo("User");
        assertThat(employee.email().getValue()).isEqualTo("dora.user@example.com");
        assertThat(employee.personalnummer().getValue()).isEqualTo("001");
        assertThat(employee.guildLead().getValue()).isEqualTo("Max Lead");
        assertThat(employee.internalProjectLead().getValue()).isEqualTo("Mia Lead");
        assertThat(employee.hasCreditCard().getValue()).isEqualTo("Yes");
    }
}
