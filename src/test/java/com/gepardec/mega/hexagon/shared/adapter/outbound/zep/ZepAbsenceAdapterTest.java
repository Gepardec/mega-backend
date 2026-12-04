package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.worktime.domain.model.Absence;
import com.gepardec.mega.hexagon.worktime.domain.model.AbsenceType;
import com.gepardec.mega.hexagon.worktime.domain.model.Absences;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepEmployeeRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepAbsence;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import io.smallrye.mutiny.Uni;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepAbsenceAdapterTest {

    @Mock
    private ZepEmployeeRestClient zepEmployeeRestClient;

    private ZepAbsenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ZepAbsenceAdapter(zepEmployeeRestClient);
    }

    @Test
    void fetchAbsencesForEmployee_shouldExpandRangesAndMapKnownCodes() {
        YearMonth month = YearMonth.of(2026, 3);
        ZepUsername zepUsername = ZepUsername.of("ada");
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(lastPage(
                zepAbsence(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 3), "UB")
        ));

        Absences absences = adapter.fetchAbsencesForEmployee(zepUsername, month);

        assertThat(absences).isEqualTo(new Absences(List.of(
                new Absence(LocalDate.of(2026, 3, 2), AbsenceType.VACATION, false),
                new Absence(LocalDate.of(2026, 3, 3), AbsenceType.VACATION, false)
        )));
    }

    @Test
    void fetchAbsencesForEmployee_shouldSkipAbsencesWithUnknownCode() {
        YearMonth month = YearMonth.of(2026, 3);
        ZepUsername zepUsername = ZepUsername.of("ada");
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(lastPage(
                zepAbsence(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 3), "UB"),
                zepAbsence(LocalDate.of(2026, 3, 4), LocalDate.of(2026, 3, 4), "???")
        ));

        Absences absences = adapter.fetchAbsencesForEmployee(zepUsername, month);

        assertThat(absences).isEqualTo(new Absences(List.of(
                new Absence(LocalDate.of(2026, 3, 2), AbsenceType.VACATION, false),
                new Absence(LocalDate.of(2026, 3, 3), AbsenceType.VACATION, false)
        )));
    }

    @Test
    void fetchAbsencesForEmployee_whenAbsenceApproved_thenDaysMarkedApproved() {
        YearMonth month = YearMonth.of(2026, 3);
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(lastPage(
                zepAbsence(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 3), "UB", true)
        ));

        Absences absences = adapter.fetchAbsencesForEmployee(ZepUsername.of("ada"), month);

        assertThat(absences).isEqualTo(new Absences(List.of(
                new Absence(LocalDate.of(2026, 3, 2), AbsenceType.VACATION, true),
                new Absence(LocalDate.of(2026, 3, 3), AbsenceType.VACATION, true)
        )));
    }

    @Test
    void fetchAbsencesForEmployee_whenApprovedAndNotApproved_thenUnapprovedStillReturned() {
        YearMonth month = YearMonth.of(2026, 3);
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(lastPage(
                zepAbsence(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 2), "UB", true),
                zepAbsence(LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 5), "KR", false)
        ));

        Absences absences = adapter.fetchAbsencesForEmployee(ZepUsername.of("ada"), month);

        assertThat(absences).isEqualTo(new Absences(List.of(
                new Absence(LocalDate.of(2026, 3, 2), AbsenceType.VACATION, true),
                new Absence(LocalDate.of(2026, 3, 5), AbsenceType.PAID_SICK_LEAVE, false)
        )));
    }

    @Test
    void fetchAbsencesForEmployee_whenZepApprovedIsNull_thenNotApproved() throws Exception {
        YearMonth month = YearMonth.of(2026, 3);
        ZepAbsence fromJson = new ObjectMapper().registerModule(new JavaTimeModule()).readValue("""
                {"start_date": "2026-03-02", "end_date": "2026-03-02", "absence_reason_id": "UB", "approved": null}
                """, ZepAbsence.class);
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(lastPage(fromJson));

        Absences absences = adapter.fetchAbsencesForEmployee(ZepUsername.of("ada"), month);

        assertThat(absences).isEqualTo(new Absences(List.of(new Absence(LocalDate.of(2026, 3, 2), AbsenceType.VACATION, false))));
    }

    @Test
    void fetchAbsencesForEmployee_whenNoZepAbsences_thenEmpty() {
        YearMonth month = YearMonth.of(2026, 3);
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(lastPage());

        Absences absences = adapter.fetchAbsencesForEmployee(ZepUsername.of("ada"), month);

        assertThat(absences.isEmpty()).isTrue();
    }

    @Test
    void fetchAbsencesForEmployee_whenAbsenceSpansMonthBoundary_thenDaysInsideTheMonthAreKept() {
        YearMonth month = YearMonth.of(2026, 6);
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(lastPage(
                zepAbsence(LocalDate.of(2026, 6, 29), LocalDate.of(2026, 7, 1), "KR")
        ));

        Absences absences = adapter.fetchAbsencesForEmployee(ZepUsername.of("ada"), month);

        assertThat(absences).isEqualTo(new Absences(List.of(
                new Absence(LocalDate.of(2026, 6, 29), AbsenceType.PAID_SICK_LEAVE, false),
                new Absence(LocalDate.of(2026, 6, 30), AbsenceType.PAID_SICK_LEAVE, false)
        )));
    }

    @Test
    void fetchAbsencesForEmployee_whenAbsenceOutsideTheMonth_thenDropped() {
        YearMonth month = YearMonth.of(2026, 3);
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(lastPage(
                zepAbsence(LocalDate.of(2026, 2, 2), LocalDate.of(2026, 2, 3), "UB"),
                zepAbsence(LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 9), "UB"),
                zepAbsence(LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 2), "UB")
        ));

        Absences absences = adapter.fetchAbsencesForEmployee(ZepUsername.of("ada"), month);

        assertThat(absences).isEqualTo(new Absences(List.of(
                new Absence(LocalDate.of(2026, 3, 9), AbsenceType.VACATION, false)
        )));
    }

    @Test
    void fetchAbsencesForEmployee_whenSeveralPages_thenAbsencesOfAllPagesAreKept() {
        YearMonth month = YearMonth.of(2026, 3);
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(pageWithNext(
                zepAbsence(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 2), "UB")
        ));
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 2)).thenReturn(lastPage(
                zepAbsence(LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 5), "UB")
        ));

        Absences absences = adapter.fetchAbsencesForEmployee(ZepUsername.of("ada"), month);

        assertThat(absences).isEqualTo(new Absences(List.of(
                new Absence(LocalDate.of(2026, 3, 2), AbsenceType.VACATION, false),
                new Absence(LocalDate.of(2026, 3, 5), AbsenceType.VACATION, false)
        )));
    }

    @Test
    void fetchAbsencesForEmployee_whenZepFails_thenErrorIsPropagated() {
        RuntimeException failure = new RuntimeException("Service unavailable");
        when(zepEmployeeRestClient.getAbsencesByUsername("ada", 1)).thenReturn(Uni.createFrom().failure(failure));

        assertThatThrownBy(() -> adapter.fetchAbsencesForEmployee(ZepUsername.of("ada"), YearMonth.of(2026, 3)))
                .isSameAs(failure);
    }

    private static Uni<ZepResponse<List<ZepAbsence>>> pageWithNext(ZepAbsence... absences) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(absences), new ZepResponse.Links(null, "next")));
    }

    private static Uni<ZepResponse<List<ZepAbsence>>> lastPage(ZepAbsence... absences) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(absences), new ZepResponse.Links(null, null)));
    }

    private ZepAbsence zepAbsence(LocalDate startDate, LocalDate endDate, String reason) {
        return zepAbsence(startDate, endDate, reason, false);
    }

    private ZepAbsence zepAbsence(LocalDate startDate, LocalDate endDate, String reason, boolean approved) {
        return Instancio.of(ZepAbsence.class)
                .set(field(ZepAbsence::startDate), startDate)
                .set(field(ZepAbsence::endDate), endDate)
                .set(field(ZepAbsence::absenceReason), reason)
                .set(field(ZepAbsence::approved), approved)
                .create();
    }
}
