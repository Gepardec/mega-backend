package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectTask;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectTask;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA, unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface ZepProjectTaskMapper {

    @Mapping(target = "projectZepId", source = "projectId")
    @Mapping(target = "zepTaskId", source = "id")
    ProjectTask toDomain(ZepProjectTask task);
}
