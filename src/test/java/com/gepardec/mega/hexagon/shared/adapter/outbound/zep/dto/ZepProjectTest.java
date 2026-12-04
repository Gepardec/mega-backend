package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class ZepProjectTest {

    @Inject
    ObjectMapper objectMapper;

    @Test
    void deserialize_whenCustomerNumberExceedsIntegerRange_thenKeptAsString() throws Exception {
        // Given
        String json = """
                {"id": 1, "name": "Project", "customer_id": "451269016786"}
                """;

        // When
        ZepProject project = objectMapper.readValue(json, ZepProject.class);

        // Then
        assertThat(project.customerId()).isEqualTo("451269016786");
    }

    @Test
    void deserialize_whenCustomerNumberHasLeadingZeros_thenLeadingZerosAreKept() throws Exception {
        // Given
        String json = """
                {"id": 1, "name": "Project", "customer_id": "001"}
                """;

        // When
        ZepProject project = objectMapper.readValue(json, ZepProject.class);

        // Then
        assertThat(project.customerId()).isEqualTo("001");
    }

    @Test
    void deserialize_whenCustomerIdIsNull_thenCustomerIdIsNull() throws Exception {
        // Given
        String json = """
                {"id": 1, "name": "Project", "customer_id": null}
                """;

        // When
        ZepProject project = objectMapper.readValue(json, ZepProject.class);

        // Then
        assertThat(project.customerId()).isNull();
    }
}
