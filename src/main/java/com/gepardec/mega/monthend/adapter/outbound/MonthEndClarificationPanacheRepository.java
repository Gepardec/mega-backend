package com.gepardec.mega.monthend.adapter.outbound;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class MonthEndClarificationPanacheRepository implements PanacheRepository<MonthEndClarificationEntity> {
}
