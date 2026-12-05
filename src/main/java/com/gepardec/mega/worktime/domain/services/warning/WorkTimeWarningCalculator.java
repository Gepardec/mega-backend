package com.gepardec.mega.worktime.domain.services.warning;

import com.gepardec.mega.worktime.domain.model.WarningRule;
import com.gepardec.mega.worktime.domain.model.WorkTimeEvaluation;
import com.gepardec.mega.worktime.domain.model.WorkTimeWarning;

import java.util.List;

public interface WorkTimeWarningCalculator {
    WarningRule rule();

    List<WorkTimeWarning> calculate(WorkTimeEvaluation evaluation);
}
