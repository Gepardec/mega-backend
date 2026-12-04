package com.gepardec.mega.hexagon.shared.adapter.inbound.rest;

import com.gepardec.mega.hexagon.generated.model.ApplicationInfoDto;
import com.gepardec.mega.hexagon.generated.model.ClientConfigDto;
import com.gepardec.mega.hexagon.shared.application.configuration.BuildInfo;
import com.gepardec.mega.hexagon.shared.application.configuration.OAuthConfig;
import com.gepardec.mega.hexagon.shared.application.configuration.PersonioConfig;
import com.gepardec.mega.hexagon.shared.application.configuration.ZepConfig;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA)
public interface ApplicationRestMapper {

    @Mapping(target = "clientId", source = "oAuthConfig.clientId")
    @Mapping(target = "issuer", source = "oAuthConfig.issuer")
    @Mapping(target = "scope", source = "oAuthConfig.scope")
    @Mapping(target = "zepOrigin", source = "zepConfig.urlForFrontend")
    @Mapping(target = "personioOrigin", source = "personioConfig.origin")
    ClientConfigDto toDto(OAuthConfig oAuthConfig, ZepConfig zepConfig, PersonioConfig personioConfig);

    ApplicationInfoDto toDto(BuildInfo buildInfo);
}
