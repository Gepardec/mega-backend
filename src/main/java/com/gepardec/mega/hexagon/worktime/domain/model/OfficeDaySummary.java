package com.gepardec.mega.hexagon.worktime.domain.model;

/**
 * Office days, home-office days and Fridays in the office among the employee's expected working days of a payroll
 * month. Office days are expected working days without any approved absence; home office counts as an absence.
 */
public record OfficeDaySummary(
        int officeDays,
        int homeOfficeDays,
        int fridaysAtTheOffice
) {
}
