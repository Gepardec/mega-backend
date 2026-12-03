package com.gepardec.mega.hexagon.worktime.application.port.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;

public interface WorkTimeRegularWorkingTimesZepPort {

    RegularWorkingTimes fetch(ZepUsername zepUsername);
}
