package com.gepardec.mega.hexagon.user.application.port.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;

public interface ZepRegularWorkingTimesPort {

    RegularWorkingTimes fetch(ZepUsername zepUsername);
}
