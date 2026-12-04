package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class ZepProjectTaskTest {

    @Inject
    ObjectMapper objectMapper;

    @Test
    void deserialize_whenFullObservedTaskShape_thenOnlyIdNameAndProjectIdAreMapped() throws Exception {
        // Given
        ZepResponse<List<ZepProjectTask>> response;
        try (InputStream json = getClass().getResourceAsStream("/zep/rest/testresponses/projects/08_projectTask.json")) {
            // When
            response = objectMapper.readValue(json, new TypeReference<>() {
            });
        }

        // Then
        assertThat(response.data()).singleElement().satisfies(task -> {
            assertThat(task.id()).isEqualTo(873);
            assertThat(task.name()).isEqualTo("Reisepauschale");
            assertThat(task.projectId()).isEqualTo(3);
        });
    }
}
