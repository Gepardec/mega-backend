package com.gepardec.mega.hexagon.worktime.application.port.outbound;

import com.gepardec.mega.hexagon.worktime.domain.model.ProjectTask;
import com.gepardec.mega.hexagon.worktime.domain.model.ProjectTaskQuery;

import java.util.List;

public interface ZepProjectTaskPort {

    /** Returns the tasks the query selects; see {@link ProjectTaskQuery} for what a name search guarantees. */
    List<ProjectTask> fetchTasks(ProjectTaskQuery query);
}
