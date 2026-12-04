package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepEmployeeRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepMeal;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepMealEntryPort;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
public class ZepMealEntryAdapter implements ZepMealEntryPort {

    private final ZepEmployeeRestClient zepEmployeeRestClient;

    @Inject
    public ZepMealEntryAdapter(@RestClient ZepEmployeeRestClient zepEmployeeRestClient) {
        this.zepEmployeeRestClient = zepEmployeeRestClient;
    }

    @Override
    public Set<LocalDate> fetchMealEntryDates(ZepUsername zepUsername, YearMonth month) {
        Objects.requireNonNull(zepUsername, "zepUsername must not be null");
        Objects.requireNonNull(month, "month must not be null");

        Log.debug("Loading meal entries from ZEP");
        return ZepPaging.fetchAll(
                        page -> zepEmployeeRestClient.getMealsByUsername(zepUsername.value(), page),
                        "meal entries")
                .await().indefinitely()
                .stream()
                .map(ZepMeal::date)
                .filter(Objects::nonNull)
                .filter(date -> month.equals(YearMonth.from(date)))
                .map(OffsetDateTime::toLocalDate)
                .collect(Collectors.toUnmodifiableSet());
    }
}
