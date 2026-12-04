package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepEmployeeRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepRegularWorkingTimes;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTime;
import com.gepardec.mega.hexagon.user.domain.model.RegularWorkingTimes;
import io.smallrye.mutiny.Uni;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepRegularWorkingTimesAdapterTest {

    private static final ZepUsername ADA = ZepUsername.of("ada");

    @Mock
    private ZepEmployeeRestClient zepEmployeeRestClient;

    private ZepRegularWorkingTimesAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ZepRegularWorkingTimesAdapter(zepEmployeeRestClient, Mappers.getMapper(ZepRegularWorkingTimesMapper.class));
    }

    @Test
    void fetch_mapsTheWorkingTimesOfTheEmployee() {
        when(zepEmployeeRestClient.getRegularWorkingTimesByUsername("ada", 1)).thenReturn(lastPage(
                Instancio.of(ZepRegularWorkingTimes.class)
                        .set(field(ZepRegularWorkingTimes::thursday), 8.0)
                        .create()));

        RegularWorkingTimes result = adapter.fetch(ADA);

        assertThat(result.regularWorkingTimes()).singleElement()
                .satisfies(time -> assertThat(time.workingHours()).containsEntry(DayOfWeek.THURSDAY, Duration.ofHours(8)));
    }

    @Test
    void fetch_whenSeveralPages_thenWorkingTimesOfAllPagesInOrder() {
        when(zepEmployeeRestClient.getRegularWorkingTimesByUsername("ada", 1)).thenReturn(pageWithNext(startingAt(2020, 1, 1)));
        when(zepEmployeeRestClient.getRegularWorkingTimesByUsername("ada", 2)).thenReturn(lastPage(startingAt(2024, 7, 1)));

        RegularWorkingTimes result = adapter.fetch(ADA);

        assertThat(result.regularWorkingTimes()).extracting(RegularWorkingTime::start)
                .containsExactly(LocalDate.of(2020, 1, 1), LocalDate.of(2024, 7, 1));
    }

    @Test
    void fetch_whenNoWorkingTimesPresent_thenEmpty() {
        when(zepEmployeeRestClient.getRegularWorkingTimesByUsername("ada", 1)).thenReturn(lastPage());

        assertThat(adapter.fetch(ADA).regularWorkingTimes()).isEmpty();
    }

    @Test
    void fetch_whenZepFails_thenErrorIsPropagated() {
        RuntimeException failure = new RuntimeException("Service unavailable");
        when(zepEmployeeRestClient.getRegularWorkingTimesByUsername("ada", 1)).thenReturn(Uni.createFrom().failure(failure));

        assertThatThrownBy(() -> adapter.fetch(ADA)).isSameAs(failure);
    }

    private static ZepRegularWorkingTimes startingAt(int year, int month, int day) {
        return Instancio.of(ZepRegularWorkingTimes.class)
                .set(field(ZepRegularWorkingTimes::startDate), LocalDateTime.of(year, month, day, 0, 0))
                .create();
    }

    private static Uni<ZepResponse<List<ZepRegularWorkingTimes>>> pageWithNext(ZepRegularWorkingTimes... times) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(times), new ZepResponse.Links(null, "next")));
    }

    private static Uni<ZepResponse<List<ZepRegularWorkingTimes>>> lastPage(ZepRegularWorkingTimes... times) {
        return Uni.createFrom().item(new ZepResponse<>(List.of(times), new ZepResponse.Links(null, null)));
    }
}
