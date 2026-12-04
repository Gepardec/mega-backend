package com.gepardec.mega.hexagon.project.application.port.outbound;

import com.gepardec.mega.hexagon.project.domain.model.ZepProjectProfile;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import io.smallrye.mutiny.Uni;

import java.time.YearMonth;
import java.util.List;
import java.util.Set;

public interface ZepProjectPort {

    List<ZepProjectProfile> fetchAll();

    List<String> fetchLeadUsernames(int zepId);

    /**
     * @return the usernames of the employees assigned to the project in the month
     */
    Set<ZepUsername> fetchMemberUsernames(int zepId, YearMonth month);

    /**
     * Same result as {@link #fetchMemberUsernames}, for callers that fan out over many projects.
     */
    Uni<Set<ZepUsername>> fetchMemberUsernamesAsync(int zepId, YearMonth month);
}
