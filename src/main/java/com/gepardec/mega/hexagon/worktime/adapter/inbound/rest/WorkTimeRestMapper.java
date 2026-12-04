package com.gepardec.mega.hexagon.worktime.adapter.inbound.rest;

import com.gepardec.mega.hexagon.generated.model.WorkTimeReportDto;
import com.gepardec.mega.hexagon.shared.adapter.inbound.rest.SharedRefRestMapper;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeReport;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;

@Mapper(
        componentModel = MappingConstants.ComponentModel.JAKARTA,
        uses = SharedRefRestMapper.class,
        injectionStrategy = InjectionStrategy.CONSTRUCTOR
)
public interface WorkTimeRestMapper {

    WorkTimeReportDto toDto(WorkTimeReport report);
}
