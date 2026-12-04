package com.gepardec.mega.hexagon.worktime.domain.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class ProjectTaskQueryTest {

    @Test
    void allTasksOf_hasNoNameSearch() {
        ProjectTaskQuery query = ProjectTaskQuery.allTasksOf(Set.of(7));

        assertThat(query.nameSearch()).isEmpty();
    }

    @Test
    void tasksOfMatching_keepsTheNameSearch() {
        ProjectTaskQuery query = ProjectTaskQuery.tasksOfMatching(Set.of(7), "Reisepauschale");

        assertThat(query.nameSearch()).hasValue("Reisepauschale");
    }

    @Test
    void tasksOfMatching_whenBlankSearch_thenNoNameSearch() {
        ProjectTaskQuery query = ProjectTaskQuery.tasksOfMatching(Set.of(7), "  ");

        assertThat(query.nameSearch()).isEmpty();
    }

    @Test
    void constructor_copiesTheProjectIds() {
        Set<Integer> projectZepIds = new HashSet<>(Set.of(7));
        ProjectTaskQuery query = ProjectTaskQuery.allTasksOf(projectZepIds);

        projectZepIds.add(8);

        assertThat(query.projectZepIds()).containsExactly(7);
    }

    @Test
    void constructor_rejectsMissingProjectIdsOrSearch() {
        assertThatNullPointerException().isThrownBy(() -> ProjectTaskQuery.allTasksOf(null));
        assertThatNullPointerException().isThrownBy(() -> new ProjectTaskQuery(Set.of(7), null));
    }

    @Test
    void tasksOfMatching_whenNullSearch_thenRejected() {
        assertThatNullPointerException().isThrownBy(() -> ProjectTaskQuery.tasksOfMatching(Set.of(7), null));
    }

    @Test
    void equals_whenSameProjectsAndSearch_thenEqual() {
        assertThat(new ProjectTaskQuery(Set.of(7, 8), Optional.of("x")))
                .isEqualTo(ProjectTaskQuery.tasksOfMatching(Set.of(8, 7), "x"));
    }
}
