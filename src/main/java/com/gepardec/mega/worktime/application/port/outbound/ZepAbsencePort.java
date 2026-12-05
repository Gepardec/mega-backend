package com.gepardec.mega.worktime.application.port.outbound;

import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.worktime.domain.model.Absences;

import java.time.YearMonth;

public interface ZepAbsencePort {

    Absences fetchAbsencesForEmployee(ZepUsername zepUsername, YearMonth month);
}
