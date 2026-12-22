package com.gepardec.mega.user.application.port.inbound;

import com.gepardec.mega.shared.domain.model.UserRef;

import java.util.List;

public interface GetUserReferencesUseCase {

    /**
     * Returns references for the given users that are active in the month. The system actor is always included
     * when requested, although it is never active.
     */
    List<UserRef> execute(GetUserReferencesQuery query);
}
