package com.gepardec.mega.worktime.application.port.inbound;

import com.gepardec.mega.worktime.domain.model.WarningRuleSetting;

import java.util.List;

public interface ListWarningRuleSettingsUseCase {
    List<WarningRuleSetting> execute();
}
