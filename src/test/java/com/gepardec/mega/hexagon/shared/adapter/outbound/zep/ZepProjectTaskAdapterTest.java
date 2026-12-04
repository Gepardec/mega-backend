package com.gepardec.mega.hexagon.shared.adapter.outbound.zep;

import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.client.ZepProjectRestClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepProjectTask;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectTask;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectTaskQuery;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.WebApplicationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponseFixtures.lastPage;
import static com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto.ZepResponseFixtures.pageWithNext;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepProjectTaskAdapterTest {

    private static final String SEARCH = "Reisepauschale";

    @Mock
    private ZepProjectRestClient zepProjectRestClient;

    private ZepProjectTaskAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new ZepProjectTaskAdapter(zepProjectRestClient, new ZepProjectTaskMapperImpl());
    }

    @Test
    void fetchTasks_whenSeveralProjects_thenTasksOfAllAreMapped() {
        when(zepProjectRestClient.getProjectTasks(10, SEARCH, 1)).thenReturn(lastPage(zepTask(500, "Reisepauschale", 10)));
        when(zepProjectRestClient.getProjectTasks(20, SEARCH, 1)).thenReturn(lastPage(
                zepTask(600, "reisepauschale", 20), zepTask(601, "Reisepauschale Kunde", 20)));

        List<ProjectTask> tasks = adapter.fetchTasks(ProjectTaskQuery.tasksOfMatching(Set.of(10, 20), SEARCH));

        assertThat(tasks).containsExactlyInAnyOrder(
                new ProjectTask(10, 500, "Reisepauschale"),
                new ProjectTask(20, 600, "reisepauschale"),
                new ProjectTask(20, 601, "Reisepauschale Kunde"));
    }

    @Test
    void fetchTasks_whenNoNameSearch_thenAllTasksAreRequested() {
        when(zepProjectRestClient.getProjectTasks(7, null, 1)).thenReturn(lastPage(
                zepTask(1, "Projektmanagement", 7), zepTask(2, "Reisepauschale", 7)));

        List<ProjectTask> tasks = adapter.fetchTasks(ProjectTaskQuery.allTasksOf(Set.of(7)));

        assertThat(tasks).containsExactly(
                new ProjectTask(7, 1, "Projektmanagement"),
                new ProjectTask(7, 2, "Reisepauschale"));
    }

    @Test
    void fetchTasks_whenTwoPages_thenBothPagesAreRead() {
        when(zepProjectRestClient.getProjectTasks(7, SEARCH, 1)).thenReturn(pageWithNext(zepTask(1, "Reisepauschale", 7)));
        when(zepProjectRestClient.getProjectTasks(7, SEARCH, 2)).thenReturn(lastPage(zepTask(2, "Reisepauschale Kunde", 7)));

        List<ProjectTask> tasks = adapter.fetchTasks(ProjectTaskQuery.tasksOfMatching(Set.of(7), SEARCH));

        assertThat(tasks).containsExactly(
                new ProjectTask(7, 1, "Reisepauschale"),
                new ProjectTask(7, 2, "Reisepauschale Kunde"));
    }

    @Test
    void fetchTasks_whenProjectHasNoTasks_thenItContributesNothing() {
        when(zepProjectRestClient.getProjectTasks(10, SEARCH, 1)).thenReturn(lastPage());
        when(zepProjectRestClient.getProjectTasks(20, SEARCH, 1)).thenReturn(lastPage(zepTask(600, "Reisepauschale", 20)));

        assertThat(adapter.fetchTasks(ProjectTaskQuery.tasksOfMatching(Set.of(10, 20), SEARCH))).containsExactly(new ProjectTask(20, 600, "Reisepauschale"));
    }

    @Test
    void fetchTasks_whenZepAnswers404_thenProjectContributesNothing() {
        when(zepProjectRestClient.getProjectTasks(99, SEARCH, 1))
                .thenReturn(Uni.createFrom().failure(new WebApplicationException(404)));

        assertThat(adapter.fetchTasks(ProjectTaskQuery.tasksOfMatching(Set.of(99), SEARCH))).isEmpty();
    }

    @Test
    void fetchTasks_whenZepAnswersOtherError_thenErrorIsPropagated() {
        when(zepProjectRestClient.getProjectTasks(7, SEARCH, 1))
                .thenReturn(Uni.createFrom().failure(new WebApplicationException(500)));

        assertThatThrownBy(() -> adapter.fetchTasks(ProjectTaskQuery.tasksOfMatching(Set.of(7), SEARCH)))
                .isInstanceOf(WebApplicationException.class)
                .extracting(e -> ((WebApplicationException) e).getResponse().getStatus())
                .isEqualTo(500);
    }

    @Test
    void fetchTasks_whenNoProjectIds_thenNoZepCall() {
        assertThat(adapter.fetchTasks(ProjectTaskQuery.tasksOfMatching(Set.of(), SEARCH))).isEmpty();
        verifyNoInteractions(zepProjectRestClient);
    }

    private static ZepProjectTask zepTask(int id, String name, int projectId) {
        return new ZepProjectTask(id, name, projectId);
    }
}
