package com.gepardec.mega.hexagon.worktime.domain.model;

import java.time.LocalDateTime;

public record ProjectBooking(
        LocalDateTime from,
        LocalDateTime to,
        Task task,
        WorkingLocation workingLocation,
        boolean workLocationProjectRelevant,
        boolean billable,
        String note,
        Integer projectZepId,
        String process
) implements WorkTimeBooking {

    /**
     * ZEP task id of the "Arztbesuch" task of the internal project. Task ids are unique in ZEP.
     */
    public static final String DOCTOR_VISIT_PROCESS = "233";

    public boolean isDoctorVisit() {
        return DOCTOR_VISIT_PROCESS.equals(process);
    }
}
