package com.gepardec.mega.hexagon.worktime.domain.model;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public record TravelAllowanceTasks(Map<Integer, Set<Integer>> ownTaskIdsByProject) {

    /**
     * ZEP id of the project "Intern". Its "Reisepauschale" tasks are the central fallback place for travel
     * allowance, so none of them counts as a project's own travel-allowance task.
     */
    public static final int INTERN_PROJECT_ZEP_ID = 3;

    /** ZEP process "Reisepauschale" of the project "Intern". */
    public static final int INTERN_REISEPAUSCHALE_TASK_ID = 873;

    private static final String TASK_NAME = "Reisepauschale";

    public TravelAllowanceTasks {
        Objects.requireNonNull(ownTaskIdsByProject, "ownTaskIdsByProject must not be null");
        Map<Integer, Set<Integer>> copy = new HashMap<>();
        ownTaskIdsByProject.forEach((projectZepId, taskIds) -> copy.put(projectZepId, Set.copyOf(taskIds)));
        ownTaskIdsByProject = Map.copyOf(copy);
    }

    /** The ZEP tasks of the given projects that may be travel-allowance tasks; {@link #from} applies the exact rule. */
    public static ProjectTaskQuery candidatesIn(Set<Integer> projectZepIds) {
        return ProjectTaskQuery.tasksOfMatching(projectZepIds, TASK_NAME);
    }

    public static TravelAllowanceTasks none() {
        return new TravelAllowanceTasks(Map.of());
    }

    public static TravelAllowanceTasks from(Collection<ProjectTask> tasks) {
        Map<Integer, Set<Integer>> byProject = new HashMap<>();
        for (ProjectTask task : tasks) {
            if (isOwnTask(task)) {
                byProject.computeIfAbsent(task.projectZepId(), id -> new HashSet<>()).add(task.zepTaskId());
            }
        }
        return new TravelAllowanceTasks(byProject);
    }

    public boolean declaresOwnTask(Integer projectZepId) {
        return !ownTaskIds(projectZepId).isEmpty();
    }

    public Set<Integer> ownTaskIds(Integer projectZepId) {
        if (projectZepId == null) {
            return Set.of();
        }
        return ownTaskIdsByProject.getOrDefault(projectZepId, Set.of());
    }

    private static boolean isOwnTask(ProjectTask task) {
        return task.projectZepId() != INTERN_PROJECT_ZEP_ID
                && task.name() != null
                && TASK_NAME.equalsIgnoreCase(task.name().strip());
    }
}
