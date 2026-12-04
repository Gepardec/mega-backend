package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepEmployeeRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepAbsence;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepAbsencePort;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@ApplicationScoped
public class ZepAbsenceAdapter implements ZepAbsencePort {

    private final ZepEmployeeRestClient zepEmployeeRestClient;

    @Inject
    public ZepAbsenceAdapter(@RestClient ZepEmployeeRestClient zepEmployeeRestClient) {
        this.zepEmployeeRestClient = zepEmployeeRestClient;
    }

    @Override
    public Absences fetchAbsencesForEmployee(ZepUsername zepUsername, YearMonth month) {
        Objects.requireNonNull(zepUsername, "zepUsername must not be null");
        Objects.requireNonNull(month, "month must not be null");

        return new Absences(ZepPaging.fetchAll(
                        page -> zepEmployeeRestClient.getAbsencesByUsername(zepUsername.value(), page),
                        "absences")
                .await().indefinitely()
                .stream()
                .filter(zepAbsence -> overlaps(zepAbsence, month))
                .flatMap(zepAbsence -> toAbsences(zepAbsence, month))
                .toList());
    }

    private static boolean overlaps(ZepAbsence zepAbsence, YearMonth month) {
        return zepAbsence.startDate() != null && zepAbsence.endDate() != null
                && !zepAbsence.startDate().isAfter(month.atEndOfMonth())
                && !zepAbsence.endDate().isBefore(month.atDay(1));
    }

    private Stream<Absence> toAbsences(ZepAbsence zepAbsence, YearMonth month) {
        Optional<AbsenceType> type = resolveType(zepAbsence);
        if (type.isEmpty()) {
            return Stream.empty();
        }
        return expandDates(zepAbsence, month).map(date -> new Absence(date, type.get(), zepAbsence.approved()));
    }

    private Optional<AbsenceType> resolveType(ZepAbsence zepAbsence) {
        if (zepAbsence.absenceReason() == null) {
            return Optional.empty();
        }
        return AbsenceType.fromZepCode(zepAbsence.absenceReason());
    }

    private Stream<LocalDate> expandDates(ZepAbsence zepAbsence, YearMonth month) {
        if (zepAbsence.startDate() == null || zepAbsence.endDate() == null) {
            return Stream.empty();
        }

        LocalDate start = zepAbsence.startDate().isBefore(month.atDay(1))
                ? month.atDay(1)
                : zepAbsence.startDate();
        LocalDate end = zepAbsence.endDate().isAfter(month.atEndOfMonth())
                ? month.atEndOfMonth()
                : zepAbsence.endDate();

        if (start.isAfter(end)) {
            return Stream.empty();
        }

        return start.datesUntil(end.plusDays(1));
    }
}
