package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepEmployeeRestClient;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.application.port.outbound.ZepRegularWorkingTimesPort;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.Objects;

@ApplicationScoped
public class ZepRegularWorkingTimesAdapter implements ZepRegularWorkingTimesPort {

    private final ZepEmployeeRestClient zepEmployeeRestClient;
    private final ZepRegularWorkingTimesMapper mapper;

    @Inject
    public ZepRegularWorkingTimesAdapter(@RestClient ZepEmployeeRestClient zepEmployeeRestClient,
                                         ZepRegularWorkingTimesMapper mapper) {
        this.zepEmployeeRestClient = zepEmployeeRestClient;
        this.mapper = mapper;
    }

    @Override
    public RegularWorkingTimes fetch(ZepUsername zepUsername) {
        Objects.requireNonNull(zepUsername, "zepUsername must not be null");

        return new RegularWorkingTimes(mapper.toDomain(ZepPaging.fetchAll(
                        page -> zepEmployeeRestClient.getRegularWorkingTimesByUsername(zepUsername.value(), page),
                        "regular working times")
                .await().indefinitely()));
    }
}
