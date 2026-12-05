package com.gepardec.mega.worktime.adapter.outbound;

import com.gepardec.mega.worktime.domain.model.WarningRule;
import io.quarkus.hibernate.orm.panache.PanacheRepositoryBase;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class WarningRuleSettingPanacheRepository implements PanacheRepositoryBase<WarningRuleSettingEntity, WarningRule> {
}
