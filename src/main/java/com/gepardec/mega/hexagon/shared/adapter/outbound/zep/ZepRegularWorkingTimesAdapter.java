package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.application.port.outbound.ZepRegularWorkingTimesPort;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;
import com.gepardec.mega.zep.rest.service.RegularWorkingTimesService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Objects;

@ApplicationScoped
public class ZepRegularWorkingTimesAdapter implements ZepRegularWorkingTimesPort {

    private final RegularWorkingTimesService regularWorkingTimesService;
    private final ZepRegularWorkingTimesMapper mapper;

    @Inject
    public ZepRegularWorkingTimesAdapter(RegularWorkingTimesService regularWorkingTimesService,
                                                 ZepRegularWorkingTimesMapper mapper) {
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
