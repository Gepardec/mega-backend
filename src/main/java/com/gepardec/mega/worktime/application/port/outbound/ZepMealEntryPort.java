package com.gepardec.mega.worktime.application.port.outbound;

import com.gepardec.mega.shared.domain.model.ZepUsername;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Set;

public interface ZepMealEntryPort {

    Set<LocalDate> fetchMealEntryDates(ZepUsername zepUsername, YearMonth month);
}
