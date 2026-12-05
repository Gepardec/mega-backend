package com.gepardec.mega.worktime.adapter.inbound.rest;

import com.gepardec.mega.generated.model.WorkTimeReportDto;
import com.gepardec.mega.shared.adapter.inbound.rest.SharedRefRestMapper;
import com.gepardec.mega.worktime.domain.model.WorkTimeReport;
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
