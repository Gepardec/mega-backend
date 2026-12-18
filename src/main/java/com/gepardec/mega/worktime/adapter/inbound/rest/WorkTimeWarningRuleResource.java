package com.gepardec.mega.worktime.adapter.inbound.rest;

import com.gepardec.mega.generated.api.WorkTimeWarningRulesApi;
import com.gepardec.mega.generated.model.WarningRuleDto;
import com.gepardec.mega.generated.model.WarningRuleSettingUpdateDto;
import com.gepardec.mega.shared.application.security.MegaRolesAllowed;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.worktime.application.port.inbound.ListWarningRuleSettingsUseCase;
import com.gepardec.mega.worktime.application.port.inbound.UpdateWarningRuleSettingCommand;
import com.gepardec.mega.worktime.application.port.inbound.UpdateWarningRuleSettingUseCase;
import io.quarkus.security.Authenticated;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;

@RequestScoped
@Authenticated
@MegaRolesAllowed(Role.ADMIN)
public class WorkTimeWarningRuleResource implements WorkTimeWarningRulesApi {

    private final ListWarningRuleSettingsUseCase listUseCase;
    private final UpdateWarningRuleSettingUseCase updateUseCase;
    private final WarningRuleSettingRestMapper mapper;

    @Inject
    public WorkTimeWarningRuleResource(ListWarningRuleSettingsUseCase listUseCase,
                                       UpdateWarningRuleSettingUseCase updateUseCase,
                                       WarningRuleSettingRestMapper mapper) {
        this.listUseCase = listUseCase;
        this.updateUseCase = updateUseCase;
        this.mapper = mapper;
    }

    @Override
    public Response listWarningRuleSettings() {
        return Response.ok(mapper.toDto(listUseCase.execute())).build();
    }

    @Override
    public Response updateWarningRuleSetting(WarningRuleDto rule, WarningRuleSettingUpdateDto warningRuleSettingUpdateDto) {
        return Response.ok(mapper.toDto(updateUseCase.execute(new UpdateWarningRuleSettingCommand(mapper.toDomain(rule, warningRuleSettingUpdateDto))))).build();
    }
}
