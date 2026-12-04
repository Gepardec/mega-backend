package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepEmployeeRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepMeal;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import io.smallrye.mutiny.Uni;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepMealEntryAdapterTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 10);

    @Mock
    private ZepEmployeeRestClient zepEmployeeRestClient;

    private ZepMealEntryAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ZepMealEntryAdapter(zepEmployeeRestClient);
    }

    @Test
    void fetchMealEntryDates_shouldMapEachEntryToItsDate() {
        when(zepEmployeeRestClient.getMealsByUsername("ada", 1)).thenReturn(lastPage(
                meal("2026-10-12T00:00:00Z"),
                meal("2026-10-14T00:00:00Z")
        ));

        Set<LocalDate> dates = adapter.fetchMealEntryDates(ZepUsername.of("ada"), MONTH);

        assertThat(dates).containsExactlyInAnyOrder(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 14));
    }

    @Test
    void fetchMealEntryDates_whenAllFlagsFalse_shouldStillYieldTheDate() {
        when(zepEmployeeRestClient.getMealsByUsername("ada", 1)).thenReturn(lastPage(
                Instancio.of(ZepMeal.class)
                        .set(field(ZepMeal::date), OffsetDateTime.parse("2026-10-13T00:00:00Z"))
                        .set(field(ZepMeal::breakfast), false)
                        .set(field(ZepMeal::lunch), false)
                        .set(field(ZepMeal::dinner), false)
                        .create()
        ));

        Set<LocalDate> dates = adapter.fetchMealEntryDates(ZepUsername.of("ada"), MONTH);

        assertThat(dates).containsExactly(LocalDate.of(2026, 10, 13));
    }

    @Test
    void fetchMealEntryDates_whenDateMissing_shouldSkipTheEntry() {
        when(zepEmployeeRestClient.getMealsByUsername("ada", 1)).thenReturn(lastPage(
                meal(null),
                meal("2026-10-12T00:00:00Z")
        ));

        Set<LocalDate> dates = adapter.fetchMealEntryDates(ZepUsername.of("ada"), MONTH);

        assertThat(dates).containsExactly(LocalDate.of(2026, 10, 12));
    }

    @Test
    void fetchMealEntryDates_whenEntriesOutsideMonth_shouldDropThem() {
        when(zepEmployeeRestClient.getMealsByUsername("ada", 1)).thenReturn(lastPage(
                meal("2026-09-30T00:00:00Z"),
                meal("2026-10-01T00:00:00Z"),
                meal("2026-11-01T00:00:00Z")
        ));

        Set<LocalDate> dates = adapter.fetchMealEntryDates(ZepUsername.of("ada"), MONTH);

        assertThat(dates).containsExactly(LocalDate.of(2026, 10, 1));
    }

    @Test
    void fetchMealEntryDates_whenTwoPages_shouldReadBoth() {
        when(zepEmployeeRestClient.getMealsByUsername("ada", 1)).thenReturn(pageWithNext(meal("2026-10-12T00:00:00Z")));
        when(zepEmployeeRestClient.getMealsByUsername("ada", 2)).thenReturn(lastPage(meal("2026-10-14T00:00:00Z")));

        Set<LocalDate> dates = adapter.fetchMealEntryDates(ZepUsername.of("ada"), MONTH);

        assertThat(dates).containsExactlyInAnyOrder(LocalDate.of(2026, 10, 12), LocalDate.of(2026, 10, 14));
    }

    private static Uni<ZepResponse<List<ZepMeal>>> pageWithNext(ZepMeal... meals) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(meals), new ZepResponse.Links(null, "next")));
    }

    private static Uni<ZepResponse<List<ZepMeal>>> lastPage(ZepMeal... meals) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(meals), new ZepResponse.Links(null, null)));
    }

    private ZepMeal meal(String date) {
        return Instancio.of(ZepMeal.class)
                .set(field(ZepMeal::date), date == null ? null : OffsetDateTime.parse(date))
                .create();
    }
}
