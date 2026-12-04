package com.gepardec.mega.hexagon.shared.adapter.outbound.personio;

import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.Attribute;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.PersonioEmployeeDto;
import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.Named;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA)
public interface PersonioProfileMapper {

    String COMPANY_CREDIT_CARD_YES = "Ja";

    @Mapping(target = "guildLead", source = "guildLead", qualifiedByName = "blankToNull")
    @Mapping(target = "internalProjectLead", source = "internalProjectLead", qualifiedByName = "blankToNull")
    @Mapping(target = "hasCompanyCreditCard", source = "hasCreditCard", qualifiedByName = "creditCardFlag")
    PersonioProfile toProfile(PersonioEmployeeDto dto);

    @Named("blankToNull")
    default String blankToNull(Attribute<String> attribute) {
        if (attribute == null || attribute.getValue() == null || attribute.getValue().isBlank()) {
            return null;
        }
        return attribute.getValue();
    }

    @Named("creditCardFlag")
    default boolean creditCardFlag(Attribute<String> attribute) {
        return attribute != null && COMPANY_CREDIT_CARD_YES.equals(attribute.getValue());
    }
}
