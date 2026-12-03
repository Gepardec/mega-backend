package com.gepardec.mega.hexagon.worktime.application.port.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;

import java.time.YearMonth;

public interface WorkTimeAbsenceZepPort {

    Absences fetchAbsencesForEmployee(ZepUsername zepUsername, YearMonth month);
}
