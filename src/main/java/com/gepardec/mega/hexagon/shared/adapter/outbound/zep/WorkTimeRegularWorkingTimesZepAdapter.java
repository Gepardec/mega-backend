package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.WorkTimeRegularWorkingTimesZepPort;
import com.gepardec.mega.zep.rest.service.RegularWorkingTimesService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Objects;

@ApplicationScoped
public class WorkTimeRegularWorkingTimesZepAdapter implements WorkTimeRegularWorkingTimesZepPort {

    private final RegularWorkingTimesService regularWorkingTimesService;
    private final WorkTimeRegularWorkingTimesZepMapper mapper;

    @Inject
    public WorkTimeRegularWorkingTimesZepAdapter(RegularWorkingTimesService regularWorkingTimesService,
                                                 WorkTimeRegularWorkingTimesZepMapper mapper) {
        this.regularWorkingTimesService = regularWorkingTimesService;
        this.mapper = mapper;
    }

    @Override
    public RegularWorkingTimes fetch(ZepUsername zepUsername) {
        Objects.requireNonNull(zepUsername, "zepUsername must not be null");

        return new RegularWorkingTimes(mapper.toDomain(
                regularWorkingTimesService.getRegularWorkingTimesByUsername(zepUsername.value())));
    }
}
