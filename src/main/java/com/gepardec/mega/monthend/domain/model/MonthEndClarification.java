package com.gepardec.mega.monthend.domain.model;

import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;

import java.time.Instant;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public record MonthEndClarification(
        MonthEndClarificationId id,
        YearMonth month,
        ProjectId projectId,
        UserId subjectEmployeeId,
        UserId createdBy,
        SourceSystem sourceSystem,
        MonthEndClarificationKind kind,
        Set<UserId> eligibleProjectLeadIds,
        MonthEndClarificationStatus status,
        String text,
        String resolutionNote,
        UserId resolvedBy,
        Instant createdAt,
        Instant resolvedAt,
        Instant lastModifiedAt
) {

    public MonthEndClarification {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(month, "month must not be null");
        Objects.requireNonNull(projectId, "projectId must not be null");
        Objects.requireNonNull(createdBy, "createdBy must not be null");
        Objects.requireNonNull(sourceSystem, "sourceSystem must not be null");
        Objects.requireNonNull(eligibleProjectLeadIds, "eligibleProjectLeadIds must not be null");
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(lastModifiedAt, "lastModifiedAt must not be null");

        eligibleProjectLeadIds = Set.copyOf(eligibleProjectLeadIds);
        text = requireNonBlank(text, "text must not be blank");
        resolutionNote = normalizeOptionalText(resolutionNote);

        validateEligibleLeads(eligibleProjectLeadIds);
        validateTimestamps(createdAt, resolvedAt, lastModifiedAt);
        validateResolutionState(kind, status, resolutionNote, resolvedBy, resolvedAt);
    }

    public static MonthEndClarification createBySystem(
            MonthEndClarificationId id,
            YearMonth month,
            ProjectId projectId,
            UserId subjectEmployeeId,
            Set<UserId> eligibleProjectLeadIds,
            String text,
            Instant createdAt
    ) {
        requireEligibleLeads(projectId, month, eligibleProjectLeadIds);
        return new MonthEndClarification(
                id,
                month,
                projectId,
                subjectEmployeeId,
                SystemActor.USER_ID,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                eligibleProjectLeadIds,
                MonthEndClarificationStatus.OPEN,
                text,
                null,
                null,
                createdAt,
                null,
                createdAt
        );
    }

    public static MonthEndClarification create(
            MonthEndClarificationId id,
            YearMonth month,
            ProjectId projectId,
            UserId subjectEmployeeId,
            UserId createdBy,
            SourceSystem sourceSystem,
            MonthEndClarificationKind requestedKind,
            Set<UserId> eligibleProjectLeadIds,
            String text,
            Instant createdAt
    ) {
        requireEligibleLeads(projectId, month, eligibleProjectLeadIds);
        MonthEndClarificationKind kind = requestedKind != null ? requestedKind : defaultKind(createdBy, subjectEmployeeId);
        MonthEndClarification clarification = new MonthEndClarification(
                id,
                month,
                projectId,
                subjectEmployeeId,
                createdBy,
                sourceSystem,
                kind,
                eligibleProjectLeadIds,
                kind == MonthEndClarificationKind.INFO ? null : MonthEndClarificationStatus.OPEN,
                text,
                null,
                null,
                createdAt,
                null,
                createdAt
        );
        // Creation-time authorization, deliberately not a structural invariant of stored clarifications.
        validateCreator(clarification);
        return clarification;
    }

    public MonthEndClarification editText(UserId actorId, String updatedText, Instant modifiedAt) {
        Objects.requireNonNull(actorId, "actorId must not be null");
        Objects.requireNonNull(modifiedAt, "modifiedAt must not be null");

        if (status == MonthEndClarificationStatus.DONE) {
            throw new DomainException(ErrorCode.CLARIFICATION_CLOSED, "done clarifications cannot be edited");
        }

        if (!canEditText(actorId)) {
            throw new DomainException(ErrorCode.FORBIDDEN, "actor is not allowed to edit clarification text");
        }

        return new MonthEndClarification(
                id,
                month,
                projectId,
                subjectEmployeeId,
                createdBy,
                sourceSystem,
                kind,
                eligibleProjectLeadIds,
                status,
                updatedText,
                resolutionNote,
                resolvedBy,
                createdAt,
                resolvedAt,
                modifiedAt
        );
    }

    public MonthEndClarification resolve(UserId actorId, String note, Instant completedAt) {
        Objects.requireNonNull(actorId, "actorId must not be null");
        Objects.requireNonNull(completedAt, "completedAt must not be null");

        if (kind == MonthEndClarificationKind.INFO) {
            throw new DomainException(ErrorCode.CLARIFICATION_NOT_RESOLVABLE, "info notes cannot be resolved");
        }

        if (status == MonthEndClarificationStatus.DONE) {
            return this;
        }

        if (!canBeResolvedBy(actorId)) {
            throw new DomainException(ErrorCode.FORBIDDEN, "actor is not allowed to resolve clarification");
        }

        return new MonthEndClarification(
                id,
                month,
                projectId,
                subjectEmployeeId,
                createdBy,
                sourceSystem,
                kind,
                eligibleProjectLeadIds,
                MonthEndClarificationStatus.DONE,
                text,
                note,
                actorId,
                createdAt,
                completedAt,
                completedAt
        );
    }

    public void requireDeletableBy(UserId actorId) {
        Objects.requireNonNull(actorId, "actorId must not be null");

        if (status == MonthEndClarificationStatus.DONE) {
            throw new DomainException(ErrorCode.CLARIFICATION_CLOSED, "done clarifications cannot be deleted");
        }

        if (!canDelete(actorId)) {
            throw new DomainException(ErrorCode.FORBIDDEN, "actor is not allowed to delete this clarification");
        }
    }

    public boolean isOpen() {
        return kind == MonthEndClarificationKind.CLARIFICATION && status == MonthEndClarificationStatus.OPEN;
    }

    public boolean canEditText(UserId actorId) {
        Objects.requireNonNull(actorId, "actorId must not be null");
        return sourceSystem != SourceSystem.ZEP && isEditableState() && actorId.equals(createdBy);
    }

    public boolean canBeResolvedBy(UserId actorId) {
        Objects.requireNonNull(actorId, "actorId must not be null");
        return isOpen() && isInvolved(actorId) && !SystemActor.USER_ID.equals(actorId);
    }

    public boolean canDelete(UserId actorId) {
        Objects.requireNonNull(actorId, "actorId must not be null");
        return isEditableState() && actorId.equals(createdBy) && !SystemActor.USER_ID.equals(createdBy);
    }

    private boolean isEditableState() {
        return kind == MonthEndClarificationKind.INFO || isOpen();
    }

    public boolean isInvolved(UserId actorId) {
        Objects.requireNonNull(actorId, "actorId must not be null");
        return eligibleProjectLeadIds.contains(actorId)
                || (subjectEmployeeId != null && subjectEmployeeId.equals(actorId));
    }

    public Set<UserId> referencedUserIds() {
        Set<UserId> ids = new HashSet<>();
        ids.add(createdBy);
        if (subjectEmployeeId != null) {
            ids.add(subjectEmployeeId);
        }
        if (resolvedBy != null) {
            ids.add(resolvedBy);
        }
        return ids;
    }

    // A project without an active lead this month is a business state a request can run into, so it is
    // reported to the caller here rather than left to the structural invariant in the constructor.
    private static void requireEligibleLeads(ProjectId projectId, YearMonth month, Set<UserId> eligibleProjectLeadIds) {
        Objects.requireNonNull(eligibleProjectLeadIds, "eligibleProjectLeadIds must not be null");
        if (eligibleProjectLeadIds.isEmpty()) {
            throw new DomainException(
                    ErrorCode.NO_ELIGIBLE_PROJECT_LEAD,
                    "project %s has no active project lead in %s".formatted(projectId.value(), month)
            );
        }
    }

    private static void validateEligibleLeads(Set<UserId> eligibleProjectLeadIds) {
        if (eligibleProjectLeadIds.isEmpty()) {
            throw new IllegalArgumentException("eligibleProjectLeadIds must not be empty");
        }
    }

    private static void validateCreator(MonthEndClarification clarification) {
        if (!clarification.isInvolved(clarification.createdBy())) {
            throw new DomainException(ErrorCode.FORBIDDEN, "clarification creator must be the subject employee or an eligible lead");
        }
    }

    private static void validateTimestamps(Instant createdAt, Instant resolvedAt, Instant lastModifiedAt) {
        if (lastModifiedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("lastModifiedAt must not be before createdAt");
        }

        if (resolvedAt != null && resolvedAt.isBefore(createdAt)) {
            throw new IllegalArgumentException("resolvedAt must not be before createdAt");
        }
    }

    private static MonthEndClarificationKind defaultKind(UserId createdBy, UserId subjectEmployeeId) {
        return createdBy.equals(subjectEmployeeId) ? MonthEndClarificationKind.INFO : MonthEndClarificationKind.CLARIFICATION;
    }

    private static void validateResolutionState(
            MonthEndClarificationKind kind,
            MonthEndClarificationStatus status,
            String resolutionNote,
            UserId resolvedBy,
            Instant resolvedAt
    ) {
        if (kind == MonthEndClarificationKind.INFO) {
            if (status != null || resolutionNote != null || resolvedBy != null || resolvedAt != null) {
                throw new IllegalArgumentException("info notes must not have status or resolution metadata");
            }
            return;
        }

        Objects.requireNonNull(status, "status must not be null");

        if (status == MonthEndClarificationStatus.OPEN) {
            if (resolutionNote != null || resolvedBy != null || resolvedAt != null) {
                throw new IllegalArgumentException("open clarifications must not have resolution metadata");
            }
            return;
        }

        if (resolvedBy == null || resolvedAt == null) {
            throw new IllegalArgumentException("done clarifications must have resolver and resolvedAt");
        }
    }

    private static String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private static String normalizeOptionalText(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
