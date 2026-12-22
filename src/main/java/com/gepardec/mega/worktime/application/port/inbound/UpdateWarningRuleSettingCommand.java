package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.worktime.domain.model.WarningRuleSetting;

import java.util.Objects;

public record UpdateWarningRuleSettingCommand(WarningRuleSetting setting) {

    public UpdateWarningRuleSettingCommand {
        Objects.requireNonNull(setting, "setting must not be null");
    }
}
