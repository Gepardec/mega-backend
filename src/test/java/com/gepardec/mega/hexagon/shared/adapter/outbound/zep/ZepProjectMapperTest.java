package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepBillingType;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProject;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;

class ZepProjectMapperTest {

    private final ZepProjectMapper mapper = Mappers.getMapper(ZepProjectMapper.class);

    @ParameterizedTest
    @ValueSource(ints = {1, 2})
    void toProfile_billableTrue_forBillingTypeId1And2(int billingTypeId) {
        ZepProject project = Instancio.of(ZepProject.class)
                .set(field(ZepBillingType::id), billingTypeId)
                .create();

        var profile = mapper.toProfile(project);

        assertThat(profile.billable()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    void toProfile_billableFalse_forBillingTypeId3And4(int billingTypeId) {
        ZepProject project = Instancio.of(ZepProject.class)
                .set(field(ZepBillingType::id), billingTypeId)
                .create();

        var profile = mapper.toProfile(project);

        assertThat(profile.billable()).isFalse();
    }

    @Test
    void toProfile_billableFalse_whenBillingTypeIsNull() {
        ZepProject project = Instancio.of(ZepProject.class)
                .set(field(ZepProject::billingType), null)
                .create();

        var profile = mapper.toProfile(project);

        assertThat(profile.billable()).isFalse();
    }

    @Test
    void toProfile_shouldIgnoreZepStatus_whenProjectIsLockedWithoutEndDate() throws Exception {
        String json = """
                {
                  "id": 13,
                  "name": "Locked Project",
                  "start_date": "2024-01-01T00:00:00",
                  "status": {"id": "gesperrt", "bookable": false}
                }
                """;
        ZepProject project = new ObjectMapper().registerModule(new JavaTimeModule()).readValue(json, ZepProject.class);

        var profile = mapper.toProfile(project);

        assertThat(profile.endDate()).isNull();
        assertThat(profile.startDate()).isEqualTo(LocalDate.of(2024, 1, 1));
    }
}
