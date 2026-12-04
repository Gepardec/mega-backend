package com.gepardec.mega.hexagon.worktime.domain.model;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Which ZEP project tasks to load: the tasks of the given projects, optionally narrowed by ZEP's name search.
 * ZEP's search ignores letter case and matches substrings, so it only narrows the candidates; an exact name rule
 * stays with the caller.
 */
public record ProjectTaskQuery(Set<Integer> projectZepIds, Optional<String> nameSearch) {

    public ProjectTaskQuery {
        Objects.requireNonNull(projectZepIds, "projectZepIds must not be null");
        Objects.requireNonNull(nameSearch, "nameSearch must not be null");
        projectZepIds = Set.copyOf(projectZepIds);
        nameSearch = nameSearch.filter(search -> !search.isBlank());
    }

    public static ProjectTaskQuery allTasksOf(Set<Integer> projectZepIds) {
        return new ProjectTaskQuery(projectZepIds, Optional.empty());
    }

    public static ProjectTaskQuery tasksOfMatching(Set<Integer> projectZepIds, String nameSearch) {
        return new ProjectTaskQuery(projectZepIds, Optional.of(nameSearch));
    }
}
