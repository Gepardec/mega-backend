package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepEmployeeRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepEmployee;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepEmployeeReleaseDateUpdate;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepEmploymentPeriod;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.soap.ZepHourlyRateSoapClient;
import com.gepardec.mega.hexagon.user.domain.model.HourlyRate;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.ZepEmployeeSyncData;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.WebApplicationException;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepEmployeeAdapterTest {

    @Mock
    ZepEmployeeRestClient zepEmployeeRestClient;

    @Mock
    ZepHourlyRateSoapClient zepHourlyRateSoapClient;

    ZepEmployeeAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ZepEmployeeAdapter();
        adapter.zepEmployeeRestClient = zepEmployeeRestClient;
        adapter.zepHourlyRateSoapClient = zepHourlyRateSoapClient;
        adapter.mapper = Mappers.getMapper(ZepEmployeeMapper.class);
    }

    @Test
    void fetchAll_whenSeveralPages_thenEmployeesOfAllPagesWithTheirEmploymentPeriods() {
        // Given
        when(zepEmployeeRestClient.getAllEmployeesOfPage(1)).thenReturn(pageWithNext(employee("000-duser")));
        when(zepEmployeeRestClient.getAllEmployeesOfPage(2)).thenReturn(lastPage(employee("007-jbond")));
        when(zepEmployeeRestClient.getEmploymentPeriodByUserName("000-duser", 1)).thenReturn(lastPage(
                new ZepEmploymentPeriod(LocalDateTime.of(2017, 8, 7, 0, 0), LocalDateTime.of(2017, 9, 8, 0, 0))));
        when(zepEmployeeRestClient.getEmploymentPeriodByUserName("007-jbond", 1)).thenReturn(lastPage());

        // When
        List<ZepEmployeeSyncData> employees = adapter.fetchAll();

        // Then
        assertThat(employees).extracting(employee -> employee.zepUsername().value()).containsExactly("000-duser", "007-jbond");
        assertThat(employees.getFirst().employmentPeriods().employmentPeriods())
                .containsExactly(new EmploymentPeriod(LocalDate.of(2017, 8, 7), LocalDate.of(2017, 9, 8)));
        assertThat(employees.getLast().employmentPeriods().employmentPeriods()).isEmpty();
    }

    @Test
    void fetchAll_whenEmploymentPeriodsOnSeveralPages_thenAllPeriodsInOrderAndOpenEndKept() {
        // Given
        when(zepEmployeeRestClient.getAllEmployeesOfPage(1)).thenReturn(lastPage(employee("001-duser")));
        when(zepEmployeeRestClient.getEmploymentPeriodByUserName("001-duser", 1)).thenReturn(pageWithNext(
                new ZepEmploymentPeriod(LocalDateTime.of(2019, 1, 11, 0, 0), LocalDateTime.of(2019, 12, 31, 0, 0))));
        when(zepEmployeeRestClient.getEmploymentPeriodByUserName("001-duser", 2)).thenReturn(lastPage(
                new ZepEmploymentPeriod(LocalDateTime.of(2020, 1, 1, 0, 0), null)));

        // When
        List<ZepEmployeeSyncData> employees = adapter.fetchAll();

        // Then
        assertThat(employees.getFirst().employmentPeriods().employmentPeriods()).containsExactly(
                new EmploymentPeriod(LocalDate.of(2019, 1, 11), LocalDate.of(2019, 12, 31)),
                new EmploymentPeriod(LocalDate.of(2020, 1, 1), null));
    }

    @Test
    void updateReleaseDate_whenCalled_thenSendsUsernameAsPathAndInBody() {
        // Given
        ZepUsername username = ZepUsername.of("007-jbond");
        LocalDate releaseDate = LocalDate.of(2026, 9, 30);
        when(zepEmployeeRestClient.updateReleaseDate(any(), any())).thenReturn(Uni.createFrom().voidItem());

        // When
        adapter.updateReleaseDate(username, releaseDate).await().indefinitely();

        // Then
        ArgumentCaptor<ZepEmployeeReleaseDateUpdate> bodyCaptor = ArgumentCaptor.forClass(ZepEmployeeReleaseDateUpdate.class);
        verify(zepEmployeeRestClient).updateReleaseDate(eq("007-jbond"), bodyCaptor.capture());
        assertThat(bodyCaptor.getValue()).isEqualTo(new ZepEmployeeReleaseDateUpdate("007-jbond", releaseDate));
    }

    @Test
    void updateReleaseDate_whenCalled_thenSoapIsNotUsed() {
        // Given
        when(zepEmployeeRestClient.updateReleaseDate(any(), any())).thenReturn(Uni.createFrom().voidItem());

        // When
        adapter.updateReleaseDate(ZepUsername.of("007-jbond"), LocalDate.of(2026, 9, 30)).await().indefinitely();

        // Then
        verifyNoInteractions(zepHourlyRateSoapClient);
    }

    @Test
    void updateReleaseDate_whenClientFails_thenReturnedUniFails() {
        // Given
        WebApplicationException notFound = new WebApplicationException(404);
        when(zepEmployeeRestClient.updateReleaseDate(any(), any())).thenReturn(Uni.createFrom().failure(notFound));

        // When
        Uni<Void> result = adapter.updateReleaseDate(ZepUsername.of("007-jbond"), LocalDate.of(2026, 9, 30));

        // Then
        assertThatThrownBy(() -> result.await().indefinitely()).isSameAs(notFound);
    }

    @Test
    void updateHourlyRate_whenSubscribed_thenSendsRateAndStartDateViaSoap() {
        // When
        adapter.updateHourlyRate(ZepUsername.of("102-funger"), new HourlyRate(12.34D), LocalDate.of(2025, 1, 1))
                .await().indefinitely();

        // Then
        verify(zepHourlyRateSoapClient).updateHourlyRate("102-funger", 12.34D, "2025-01-01");
    }

    private static ZepEmployee employee(String username) {
        return Instancio.of(ZepEmployee.class)
                .set(field(ZepEmployee::username), username)
                .create();
    }

    @SafeVarargs
    private static <T> Uni<ZepResponse<List<T>>> pageWithNext(T... items) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(items), new ZepResponse.Links(null, "next")));
    }

    @SafeVarargs
    private static <T> Uni<ZepResponse<List<T>>> lastPage(T... items) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(items), new ZepResponse.Links(null, null)));
    }
}
