package com.gepardec.mega.hexagon.worktime.adapter.inbound.rest;

import com.gepardec.mega.hexagon.generated.model.WorkTimeAbsenceSummaryDto;
import com.gepardec.mega.hexagon.generated.model.WorkTimeHoursSummaryDto;
import com.gepardec.mega.hexagon.generated.model.WorkTimeOfficeDaySummaryDto;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.HoursSummary;
import com.gepardec.mega.hexagon.worktime.domain.model.OfficeDaySummary;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

import java.time.Duration;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA)
public interface WorkTimeSummaryRestMapper {

    @Mapping(target = "doctorsVisitHours", source = "doctorsVisitTime")
    WorkTimeAbsenceSummaryDto toDto(AbsenceSummary summary);

    WorkTimeOfficeDaySummaryDto toDto(OfficeDaySummary summary);

    @Mapping(target = "totalHours", source = "totalTime")
    @Mapping(target = "billableHours", source = "billableTime")
    @Mapping(target = "overtimeHours", source = "overtime")
    WorkTimeHoursSummaryDto toDto(HoursSummary summary);

    default Double toHours(Duration duration) {
        return duration == null ? null : duration.toMinutes() / 60d;
    }
}
