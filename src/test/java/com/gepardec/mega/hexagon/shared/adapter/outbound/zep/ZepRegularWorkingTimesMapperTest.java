package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepRegularWorkingTimes;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTime;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class ZepRegularWorkingTimesMapperTest {

    private final ZepRegularWorkingTimesMapper mapper = Mappers.getMapper(ZepRegularWorkingTimesMapper.class);

    @Test
    void toDomain_mapsStartDateToLocalDateAndHoursPerWeekday() {
        RegularWorkingTime result = mapper.toDomain(
                new ZepRegularWorkingTimes(LocalDateTime.of(2026, 10, 16, 0, 0), 8d, 7d, 6d, 5d, 4d, 0d, 0d));

        assertThat(result.start()).isEqualTo(LocalDate.of(2026, 10, 16));
        assertThat(result.workingHours())
                .containsEntry(DayOfWeek.MONDAY, Duration.ofHours(8))
                .containsEntry(DayOfWeek.FRIDAY, Duration.ofHours(4))
                .containsEntry(DayOfWeek.SUNDAY, Duration.ZERO);
    }

    @Test
    void toDomain_whenStartDateNull_thenStartNull() {
        RegularWorkingTime result = mapper.toDomain(new ZepRegularWorkingTimes(null, 8d, 8d, 8d, 8d, 8d, 0d, 0d));

        assertThat(result.start()).isNull();
    }

    @Test
    void toDomain_whenHoursNull_thenZeroDuration() {
        RegularWorkingTime result = mapper.toDomain(new ZepRegularWorkingTimes(null, 8d, 8d, 8d, 8d, 8d, null, null));

        assertThat(result.workingHours())
                .containsEntry(DayOfWeek.SATURDAY, Duration.ZERO)
                .containsEntry(DayOfWeek.SUNDAY, Duration.ZERO);
    }

    @Test
    void toDomain_whenFractionalHours_thenKeepsMinutes() {
        RegularWorkingTime result = mapper.toDomain(new ZepRegularWorkingTimes(null, 7.5d, 7.7d, 8d, 8d, 8d, 0d, 0d));

        assertThat(result.workingHours())
                .containsEntry(DayOfWeek.MONDAY, Duration.ofMinutes(450))
                .containsEntry(DayOfWeek.TUESDAY, Duration.ofMinutes(462));
    }
}
