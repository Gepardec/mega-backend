package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.project.domain.model.ZepProjectProfile;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepProjectRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProject;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectEmployee;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectEmployeeType;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponse;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import io.smallrye.mutiny.Uni;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepProjectAdapterTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 3);

    @Mock
    ZepProjectRestClient zepProjectRestClient;

    @Spy
    ZepProjectMapper mapper = Mappers.getMapper(ZepProjectMapper.class);

    @InjectMocks
    ZepProjectAdapter adapter;

    @Test
    void fetchAll_mapsProjectsOfAllPages() {
        ZepProject alpha = Instancio.of(ZepProject.class)
                .set(field(ZepProject::id), 1)
                .set(field(ZepProject::name), "Alpha")
                .create();
        ZepProject beta = Instancio.of(ZepProject.class)
                .set(field(ZepProject::id), 2)
                .set(field(ZepProject::name), "Beta")
                .create();
        when(zepProjectRestClient.getProjectByStartEnd(null, null, 1)).thenReturn(pageWithNext(alpha));
        when(zepProjectRestClient.getProjectByStartEnd(null, null, 2)).thenReturn(lastPage(beta));

        var profiles = adapter.fetchAll();

        assertThat(profiles).extracting(ZepProjectProfile::zepId, ZepProjectProfile::name)
                .containsExactly(tuple(1, "Alpha"), tuple(2, "Beta"));
    }

    @Test
    void fetchAll_mapsDateFieldsCorrectly() {
        ZepProject project = Instancio.of(ZepProject.class)
                .set(field(ZepProject::startDate), LocalDateTime.of(2024, 1, 1, 0, 0))
                .set(field(ZepProject::endDate), LocalDateTime.of(2024, 12, 31, 0, 0))
                .create();
        when(zepProjectRestClient.getProjectByStartEnd(null, null, 1)).thenReturn(lastPage(project));

        var profiles = adapter.fetchAll();

        assertThat(profiles.getFirst().startDate()).isEqualTo(LocalDateTime.of(2024, 1, 1, 0, 0).toLocalDate());
        assertThat(profiles.getFirst().endDate()).isEqualTo(LocalDateTime.of(2024, 12, 31, 0, 0).toLocalDate());
    }

    @Test
    void fetchAll_handlesNullDates() {
        ZepProject noEnd = Instancio.of(ZepProject.class)
                .set(field(ZepProject::endDate), null)
                .create();
        when(zepProjectRestClient.getProjectByStartEnd(null, null, 1)).thenReturn(lastPage(noEnd));

        var profiles = adapter.fetchAll();

        assertThat(profiles.getFirst().endDate()).isNull();
    }

    @Test
    void fetchLeadUsernames_filtersLeadsByTypeIdNonZero() {
        when(zepProjectRestClient.getProjectEmployees(42, 1)).thenReturn(lastPage(
                lead("lead1", 1),
                lead("regular", 0),
                lead("lead2", 2)
        ));

        List<String> leads = adapter.fetchLeadUsernames(42);

        assertThat(leads)
                .containsExactlyInAnyOrder("lead1", "lead2")
                .doesNotContain("regular");
    }

    @Test
    void fetchLeadUsernames_whenLeadNoLongerActive_thenStillALead() {
        ZepProjectEmployee pastLead = Instancio.of(ZepProjectEmployee.class)
                .set(field(ZepProjectEmployee::username), "former")
                .set(field(ZepProjectEmployeeType::id), 1)
                .set(field(ZepProjectEmployee::from), LocalDateTime.of(2020, 1, 1, 0, 0))
                .set(field(ZepProjectEmployee::to), LocalDateTime.of(2020, 12, 31, 0, 0))
                .create();
        when(zepProjectRestClient.getProjectEmployees(42, 1)).thenReturn(lastPage(pastLead));

        assertThat(adapter.fetchLeadUsernames(42)).containsExactly("former");
    }

    @Test
    void fetchLeadUsernames_excludesEmployeesWithNullType() {
        ZepProjectEmployee noType = Instancio.of(ZepProjectEmployee.class)
                .set(field(ZepProjectEmployee::username), "noteam")
                .set(field(ZepProjectEmployee::type), null)
                .create();
        when(zepProjectRestClient.getProjectEmployees(10, 1)).thenReturn(lastPage(noType));

        List<String> leads = adapter.fetchLeadUsernames(10);

        assertThat(leads).isEmpty();
    }

    @Test
    void fetchLeadUsernames_returnsEmptyWhenNoLeads() {
        when(zepProjectRestClient.getProjectEmployees(99, 1)).thenReturn(lastPage());

        List<String> leads = adapter.fetchLeadUsernames(99);

        assertThat(leads).isEmpty();
    }

    @Test
    void fetchMemberUsernames_returnsDistinctUsernames() {
        when(zepProjectRestClient.getProjectEmployees(11, 1)).thenReturn(lastPage(
                memberNamed("ada"), memberNamed("grace"), memberNamed("ada")
        ));

        assertThat(adapter.fetchMemberUsernames(11, MONTH))
                .containsExactly(ZepUsername.of("ada"), ZepUsername.of("grace"));
    }

    @Test
    void fetchMemberUsernames_readsAllPages() {
        when(zepProjectRestClient.getProjectEmployees(11, 1)).thenReturn(pageWithNext(memberNamed("ada")));
        when(zepProjectRestClient.getProjectEmployees(11, 2)).thenReturn(lastPage(memberNamed("grace")));

        assertThat(adapter.fetchMemberUsernames(11, MONTH))
                .containsExactly(ZepUsername.of("ada"), ZepUsername.of("grace"));
    }

    @Test
    void fetchMemberUsernames_dropsNullAndBlankUsernames() {
        when(zepProjectRestClient.getProjectEmployees(11, 1)).thenReturn(lastPage(
                memberNamed("ada"), memberNamed(null), memberNamed(" ")
        ));

        assertThat(adapter.fetchMemberUsernames(11, MONTH)).containsExactly(ZepUsername.of("ada"));
    }

    @Test
    void fetchMemberUsernames_dropsMembersNotActiveInTheMonth() {
        when(zepProjectRestClient.getProjectEmployees(11, 1)).thenReturn(lastPage(
                memberNamed("ada"),
                member("left", LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 2, 28, 0, 0)),
                member("joinsLater", LocalDateTime.of(2026, 4, 1, 0, 0), null),
                member("leavesMidMonth", LocalDateTime.of(2025, 1, 1, 0, 0), LocalDateTime.of(2026, 3, 15, 0, 0))
        ));

        assertThat(adapter.fetchMemberUsernames(11, MONTH))
                .containsExactly(ZepUsername.of("ada"), ZepUsername.of("leavesMidMonth"));
    }

    @Test
    void fetchMemberUsernamesAsync_returnsDistinctUsernames() {
        when(zepProjectRestClient.getProjectEmployees(11, 1)).thenReturn(lastPage(
                memberNamed("ada"), memberNamed("grace"), memberNamed("ada")
        ));

        assertThat(adapter.fetchMemberUsernamesAsync(11, MONTH).await().indefinitely())
                .containsExactly(ZepUsername.of("ada"), ZepUsername.of("grace"));
    }

    @Test
    void fetchMemberUsernamesAsync_dropsNullAndBlankUsernames() {
        when(zepProjectRestClient.getProjectEmployees(11, 1)).thenReturn(lastPage(
                memberNamed("ada"), memberNamed(null), memberNamed(" ")
        ));

        assertThat(adapter.fetchMemberUsernamesAsync(11, MONTH).await().indefinitely())
                .containsExactly(ZepUsername.of("ada"));
    }

    @Test
    void fetchMemberUsernamesAsync_dropsMembersNotActiveInTheMonth() {
        when(zepProjectRestClient.getProjectEmployees(11, 1)).thenReturn(lastPage(
                memberNamed("ada"),
                member("left", LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 2, 28, 0, 0))
        ));

        assertThat(adapter.fetchMemberUsernamesAsync(11, MONTH).await().indefinitely())
                .containsExactly(ZepUsername.of("ada"));
    }

    private static ZepProjectEmployee lead(String username, int typeId) {
        return Instancio.of(ZepProjectEmployee.class)
                .set(field(ZepProjectEmployee::username), username)
                .set(field(ZepProjectEmployeeType::id), typeId)
                .create();
    }

    /** A member without assignment dates, so active in every month. */
    private static ZepProjectEmployee memberNamed(String username) {
        return member(username, null, null);
    }

    private static ZepProjectEmployee member(String username, LocalDateTime from, LocalDateTime to) {
        return Instancio.of(ZepProjectEmployee.class)
                .set(field(ZepProjectEmployee::username), username)
                .set(field(ZepProjectEmployee::from), from)
                .set(field(ZepProjectEmployee::to), to)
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
