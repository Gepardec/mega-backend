package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.application.port.outbound.ZepEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.HourlyRate;
import com.gepardec.mega.hexagon.user.domain.model.ZepEmployeeSyncData;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepEmployeeRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepEmployee;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepEmploymentPeriod;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.soap.ZepHourlyRateSoapClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepEmployeeReleaseDateUpdate;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.LocalDate;
import java.util.List;

@ApplicationScoped
public class ZepEmployeeAdapter implements ZepEmployeePort {

    @Inject
    ZepEmployeeMapper mapper;

    @Inject
    ZepHourlyRateSoapClient zepHourlyRateSoapClient;

    @RestClient
    ZepEmployeeRestClient zepEmployeeRestClient;

    @Override
    public List<ZepEmployeeSyncData> fetchAll() {
        return ZepPaging.fetchAll(zepEmployeeRestClient::getAllEmployeesOfPage, "employees")
                .await().indefinitely()
                .stream()
                .map(this::toSyncData)
                .toList();
    }

    @Override
    public Uni<Void> updateReleaseDate(ZepUsername username, LocalDate releaseDate) {
        Log.infof("Updating release date in ZEP for %s", username.value());
        return zepEmployeeRestClient.updateReleaseDate(
                username.value(),
                new ZepEmployeeReleaseDateUpdate(username.value(), releaseDate)
        );
    }

    @Override
    public Uni<Void> updateHourlyRate(ZepUsername username, HourlyRate hourlyRate, LocalDate effectiveFrom) {
        return Uni.createFrom().item(() -> {
            zepHourlyRateSoapClient.updateHourlyRate(username.value(), hourlyRate.value(), effectiveFrom.toString());
            return null;
        }).replaceWithVoid();
    }

    private ZepEmployeeSyncData toSyncData(ZepEmployee zepEmployee) {
        String username = zepEmployee.username();

        EmploymentPeriods employmentPeriods = new EmploymentPeriods(
                fetchEmploymentPeriods(username).stream()
                        .map(period -> new EmploymentPeriod(
                                period.startDate() != null ? period.startDate().toLocalDate() : null,
                                period.endDate() != null ? period.endDate().toLocalDate() : null
                        ))
                        .toList()
        );

        return mapper.toSyncData(zepEmployee, employmentPeriods);
    }

    private List<ZepEmploymentPeriod> fetchEmploymentPeriods(String username) {
        return ZepPaging.fetchAll(
                        page -> zepEmployeeRestClient.getEmploymentPeriodByUserName(username, page),
                        "employment periods")
                .await().indefinitely();
    }
}
