package com.gepardec.mega.hexagon.monthend.domain.port.outbound;

import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.hexagon.monthend.domain.model.MonthEndScope;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public interface MonthEndClarificationRepository {

    Optional<MonthEndClarification> findById(MonthEndClarificationId id);

    List<MonthEndClarification> findClarifications(YearMonth month, MonthEndScope scope);

    void save(MonthEndClarification clarification);

    void delete(MonthEndClarificationId id);
}
