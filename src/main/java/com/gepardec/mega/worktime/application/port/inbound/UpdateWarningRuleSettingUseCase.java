package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.worktime.domain.model.WarningRuleSetting;

public interface UpdateWarningRuleSettingUseCase {
    WarningRuleSetting execute(UpdateWarningRuleSettingCommand command);
}
