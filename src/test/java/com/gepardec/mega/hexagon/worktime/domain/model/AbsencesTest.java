package com.gepardec.mega.hexagon.worktime.domain.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

class AbsencesTest {

    private static final LocalDate MONDAY = LocalDate.of(2026, 10, 12);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final LocalDate WEDNESDAY = MONDAY.plusDays(2);

    private static final Absences EMPTY = new Absences(List.of());

    @Test
    void constructor_whenListIsNull_thenThrows() {
        assertThatNullPointerException().isThrownBy(() -> new Absences(null));
    }

    @Test
    void constructor_whenListContainsNull_thenThrows() {
        assertThatNullPointerException().isThrownBy(() -> new Absences(Arrays.asList((Absence) null)));
    }

    @Test
    void constructor_whenSourceListChanges_thenValuesStayUnchangedAndUnmodifiable() {
        Absence vacation = new Absence(MONDAY, AbsenceType.VACATION, true);
        List<Absence> source = new ArrayList<>(List.of(vacation));

        Absences absences = new Absences(source);
        source.clear();

        assertThat(absences.values()).isUnmodifiable().containsExactly(vacation);
    }

    @Test
    void operations_whenEmpty_thenYieldEmptyResults() {
        assertThat(EMPTY.isEmpty()).isTrue();
        assertThat(EMPTY.approved()).isEqualTo(EMPTY);
        assertThat(EMPTY.on(Set.of(MONDAY))).isEqualTo(EMPTY);
        assertThat(EMPTY.ofType(AbsenceType.VACATION)).isEqualTo(EMPTY);
        assertThat(EMPTY.excluding(EnumSet.of(AbsenceType.HOME_OFFICE))).isEqualTo(EMPTY);
        assertThat(EMPTY.reducingTargetHours()).isEqualTo(EMPTY);
        assertThat(EMPTY.dates()).isEmpty();
        assertThat(EMPTY.datesByType()).isEmpty();
    }

    @Test
    void approved_whenMixedApproval_thenKeepsOnlyApprovedAbsences() {
        Absence approved = new Absence(MONDAY, AbsenceType.VACATION, true);
        Absence pending = new Absence(TUESDAY, AbsenceType.VACATION, false);

        Absences result = new Absences(List.of(approved, pending)).approved();

        assertThat(result).containsExactly(approved);
    }

    @Test
    void on_whenSomeAbsencesFallOutsideTheDays_thenKeepsOnlyThoseOnTheDays() {
        Absence monday = new Absence(MONDAY, AbsenceType.VACATION, true);
        Absence wednesday = new Absence(WEDNESDAY, AbsenceType.VACATION, true);

        Absences result = new Absences(List.of(monday, wednesday)).on(Set.of(MONDAY, TUESDAY));

        assertThat(result).containsExactly(monday);
    }

    @Test
    void ofType_whenMixedTypes_thenKeepsOnlyThatType() {
        Absence homeOffice = new Absence(MONDAY, AbsenceType.HOME_OFFICE, true);
        Absence vacation = new Absence(TUESDAY, AbsenceType.VACATION, true);

        Absences result = new Absences(List.of(homeOffice, vacation)).ofType(AbsenceType.HOME_OFFICE);

        assertThat(result).containsExactly(homeOffice);
    }

    @Test
    void excluding_whenMixedTypes_thenDropsTheExcludedTypes() {
        Absence homeOffice = new Absence(MONDAY, AbsenceType.HOME_OFFICE, true);
        Absence training = new Absence(TUESDAY, AbsenceType.EXTERNAL_TRAINING, true);
        Absence sickLeave = new Absence(WEDNESDAY, AbsenceType.PAID_SICK_LEAVE, true);

        Absences result = new Absences(List.of(homeOffice, training, sickLeave))
                .excluding(EnumSet.of(AbsenceType.HOME_OFFICE, AbsenceType.EXTERNAL_TRAINING));

        assertThat(result).containsExactly(sickLeave);
    }

    @Test
    void excluding_whenGivenTypesAsArguments_thenDropsThoseTypes() {
        Absence homeOffice = new Absence(MONDAY, AbsenceType.HOME_OFFICE, true);
        Absence vacation = new Absence(TUESDAY, AbsenceType.VACATION, true);

        Absences result = new Absences(List.of(homeOffice, vacation)).excluding(AbsenceType.HOME_OFFICE);

        assertThat(result).containsExactly(vacation);
    }

    @Test
    void reducingTargetHours_whenMixedTypes_thenKeepsOnlyTargetReducingTypes() {
        Absence vacation = new Absence(MONDAY, AbsenceType.VACATION, true);
        Absence conference = new Absence(TUESDAY, AbsenceType.CONFERENCE, true);

        Absences result = new Absences(List.of(vacation, conference)).reducingTargetHours();

        assertThat(result).containsExactly(vacation);
    }

    @Test
    void dates_whenTwoAbsencesShareADay_thenDayIsListedOnce() {
        Absences absences = new Absences(List.of(
                new Absence(MONDAY, AbsenceType.HOME_OFFICE, true),
                new Absence(MONDAY, AbsenceType.VACATION, true),
                new Absence(TUESDAY, AbsenceType.VACATION, true)));

        assertThat(absences.dates()).isUnmodifiable().containsExactly(MONDAY, TUESDAY);
    }

    @Test
    void datesByType_whenADayHasTwoTypes_thenDayIsListedUnderEachType() {
        Absences absences = new Absences(List.of(
                new Absence(MONDAY, AbsenceType.HOME_OFFICE, true),
                new Absence(MONDAY, AbsenceType.VACATION, true),
                new Absence(TUESDAY, AbsenceType.VACATION, true)));

        Map<AbsenceType, Set<LocalDate>> result = absences.datesByType();

        assertThat(result).isUnmodifiable().containsOnly(
                Map.entry(AbsenceType.HOME_OFFICE, Set.of(MONDAY)),
                Map.entry(AbsenceType.VACATION, Set.of(MONDAY, TUESDAY)));
        assertThat(result.get(AbsenceType.VACATION)).isUnmodifiable();
    }
}
