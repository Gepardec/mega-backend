package com.gepardec.mega.worktime.application;

import com.gepardec.mega.worktime.application.port.inbound.UpdateWarningRuleSettingCommand;
import com.gepardec.mega.worktime.application.port.inbound.UpdateWarningRuleSettingUseCase;
import com.gepardec.mega.worktime.application.port.outbound.WarningRuleSettingsPort;
import com.gepardec.mega.worktime.domain.model.WarningRuleSetting;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
@Transactional
public class UpdateWarningRuleSettingService implements UpdateWarningRuleSettingUseCase {
    private final WarningRuleSettingsPort settingsPort;

    @Inject
    public UpdateWarningRuleSettingService(WarningRuleSettingsPort settingsPort) {
        this.settingsPort = settingsPort;
    }

    @Override
    public WarningRuleSetting execute(UpdateWarningRuleSettingCommand command) {
        WarningRuleSetting saved = settingsPort.save(command.setting());
        Log.infof("Warning rule setting updated: rule=%s, enabled=%s, activeFrom=%s",
                saved.rule(), saved.enabled(), saved.activeFrom());
        return saved;
    }
}
