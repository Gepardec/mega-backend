package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepRegularWorkingTimes;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTime;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ZepRegularWorkingTimesMapper {

    List<RegularWorkingTime> toDomain(List<ZepRegularWorkingTimes> values);

    @Mapping(target = "start", source = "startDate")
    @Mapping(target = "workingHours", source = ".")
    RegularWorkingTime toDomain(ZepRegularWorkingTimes value);

    default LocalDate toLocalDate(LocalDateTime dateTime) {
        return dateTime == null ? null : dateTime.toLocalDate();
    }

    default Map<DayOfWeek, Duration> toWorkingHours(ZepRegularWorkingTimes value) {
        Map<DayOfWeek, Duration> hours = new EnumMap<>(DayOfWeek.class);
        hours.put(DayOfWeek.MONDAY, toDuration(value.monday()));
        hours.put(DayOfWeek.TUESDAY, toDuration(value.tuesday()));
        hours.put(DayOfWeek.WEDNESDAY, toDuration(value.wednesday()));
        hours.put(DayOfWeek.THURSDAY, toDuration(value.thursday()));
        hours.put(DayOfWeek.FRIDAY, toDuration(value.friday()));
        hours.put(DayOfWeek.SATURDAY, toDuration(value.saturday()));
        hours.put(DayOfWeek.SUNDAY, toDuration(value.sunday()));
        return hours;
    }

    default Duration toDuration(Double hours) {
        return hours == null ? Duration.ZERO : Duration.ofMinutes(Math.round(hours * 60));
    }
}
