package com.gepardec.mega.user.application.port.outbound;

import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.domain.model.RegularWorkingTimes;

public interface ZepRegularWorkingTimesPort {

    RegularWorkingTimes fetch(ZepUsername zepUsername);
}
