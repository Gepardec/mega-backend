package com.gepardec.mega.hexagon.worktime.domain.model;

import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The absence days of an employee as read from ZEP, one entry per day and absence. Approved and unapproved absences
 * are both kept; each consumer states through {@link #approved()} whether approval matters to its rule.
 */
public record Absences(List<Absence> values) implements Iterable<Absence> {

    public Absences {
        Objects.requireNonNull(values, "values must not be null");
        if (values.stream().anyMatch(Objects::isNull)) {
            throw new NullPointerException("values must not contain null");
        }
        values = List.copyOf(values);
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    @Override
    public Iterator<Absence> iterator() {
        return values.iterator();
    }

    public Absences approved() {
        return where(Absence::approved);
    }

    public Absences on(Set<LocalDate> days) {
        Objects.requireNonNull(days, "days must not be null");
        return where(absence -> days.contains(absence.date()));
    }

    public Absences ofType(AbsenceType type) {
        Objects.requireNonNull(type, "type must not be null");
        return where(absence -> absence.type() == type);
    }

    public Absences excluding(Set<AbsenceType> types) {
        Objects.requireNonNull(types, "types must not be null");
        return where(absence -> !types.contains(absence.type()));
    }

    public Absences excluding(AbsenceType... types) {
        Objects.requireNonNull(types, "types must not be null");
        return excluding(Set.of(types));
    }

    public Absences reducingTargetHours() {
        return where(absence -> absence.type().reducesTargetHours());
    }

    public Set<LocalDate> dates() {
        Set<LocalDate> dates = new LinkedHashSet<>();
        values.forEach(absence -> dates.add(absence.date()));
        return Collections.unmodifiableSet(dates);
    }

    public Map<AbsenceType, Set<LocalDate>> datesByType() {
        Map<AbsenceType, Set<LocalDate>> datesByType = new EnumMap<>(AbsenceType.class);
        values.forEach(absence -> datesByType.computeIfAbsent(absence.type(), ignored -> new LinkedHashSet<>()).add(absence.date()));
        datesByType.replaceAll((type, dates) -> Collections.unmodifiableSet(dates));
        return Collections.unmodifiableMap(datesByType);
    }

    private Absences where(Predicate<Absence> condition) {
        return new Absences(values.stream().filter(condition).toList());
    }
}
