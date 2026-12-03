package com.gepardec.mega.hexagon.user.application.port.inbound;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;

import java.time.YearMonth;
import java.util.List;
import java.util.Set;

public interface GetUserReferencesUseCase {

    /**
     * Returns references for the given users that are active in the month. The system actor is always included
     * when requested, although it is never active.
     */
    List<UserRef> getReferences(Set<UserId> userIds, YearMonth month);
}
