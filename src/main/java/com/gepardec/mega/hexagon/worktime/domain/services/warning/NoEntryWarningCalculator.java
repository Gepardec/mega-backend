package com.gepardec.mega.hexagon.worktime.domain.services.warning;

import com.gepardec.mega.hexagon.worktime.domain.model.WarningRule;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeEvaluation;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeWarning;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType.HOME_OFFICE;
import static com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeWarningType.NO_TIME_ENTRY;

public class NoEntryWarningCalculator implements WorkTimeWarningCalculator {
    @Override
    public WarningRule rule() {
        return WarningRule.NO_TIME_ENTRY;
    }

    @Override
    public List<WorkTimeWarning> calculate(WorkTimeEvaluation evaluation) {
        Set<LocalDate> bookedDates = evaluation.bookings().bookedDates();
        // Home office is still a working day, so it never excuses a missing time entry.
        Set<LocalDate> excusedDates = evaluation.absences().approved().excluding(HOME_OFFICE).dates();
        return evaluation.expectedWorkingDays().stream()
                .filter(date -> !bookedDates.contains(date))
                .filter(date -> !excusedDates.contains(date))
                .filter(date -> date.isBefore(evaluation.evaluationDate()))
                .sorted()
                .map(date -> new WorkTimeWarning(date, NO_TIME_ENTRY, null))
                .toList();
    }
}
