package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ZepAttendanceTest {
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void deserialize_readsNote() throws Exception {
        try (InputStream json = getClass().getResourceAsStream("/zep/rest/testresponses/attendances/002-tuser/ZepAttendanceList.json")) {
            List<ZepAttendance> attendances = objectMapper.readValue(
                    objectMapper.readTree(json).get("data").traverse(),
                    new TypeReference<>() {
                    });

            assertThat(attendances.getFirst().note()).isEqualTo("Jenkins aufräumen weil Speicherplatz ausgegangen ist");
        }
    }

    @Test
    void deserialize_readsAllFieldsOfAZepPage() throws Exception {
        try (InputStream json = getClass().getResourceAsStream("/zep/rest/testresponses/attendances/001-duser/attendance1.json")) {
            ZepResponse<List<ZepAttendance>> page = objectMapper.readValue(json, new TypeReference<>() {
            });

            assertThat(page.data()).usingRecursiveFieldByFieldElementComparator().containsExactly(
                    new ZepAttendance(1, LocalDate.of(2018, 12, 11), LocalTime.of(8, 0), LocalTime.of(9, 15), "001-duser",
                            1, 1, 1.25, true, null, false, "besprechen", null, null, null, null, "Kickoff"),
                    new ZepAttendance(2, LocalDate.of(2015, 2, 11), LocalTime.of(9, 0), LocalTime.of(13, 45), "001-duser",
                            1, 2, 4.75, true, null, true, "bearbeiten", null, null, null, null, "AttendanceServiceTest implementieren"));
            assertThat(page.hasNext()).isTrue();
        }
    }

    @Test
    void deserialize_readsStartAndDestination() throws Exception {
        String json = """
                {"id": 1, "start": "Wien Hbf", "destination": "Linz"}
                """;

        ZepAttendance attendance = objectMapper.readValue(json, ZepAttendance.class);

        assertThat(attendance.start()).isEqualTo("Wien Hbf");
        assertThat(attendance.destination()).isEqualTo("Linz");
    }

    @Test
    void deserialize_whenStartAndDestinationAbsent_thenNull() throws Exception {
        ZepAttendance attendance = objectMapper.readValue("{\"id\": 1}", ZepAttendance.class);

        assertThat(attendance.start()).isNull();
        assertThat(attendance.destination()).isNull();
    }

    @Test
    void deserialize_readsDirectionOfTravel() throws Exception {
        String json = """
                {"id": 1, "direction_of_travel": {"id": "hin", "name": "Hinreise", "some_unknown_field": 1}}
                """;

        ZepAttendance attendance = objectMapper.readValue(json, ZepAttendance.class);

        assertThat(attendance.directionOfTravel()).isEqualTo(new ZepAttendanceDirectionOfTravel("hin", "Hinreise"));
    }
}
