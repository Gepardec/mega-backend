package com.gepardec.mega.monthend.domain.model;

import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;
import org.assertj.core.api.ThrowableAssert;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MonthEndClarificationTest {

    private final YearMonth month = YearMonth.of(2026, 3);
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
    private final UserId employeeId = UserId.of(Instancio.create(UUID.class));
    private final UserId leadA = UserId.of(Instancio.create(UUID.class));
    private final UserId leadB = UserId.of(Instancio.create(UUID.class));
    private final Instant createdAt = Instant.parse("2026-03-31T08:00:00Z");

    @Test
    void create_shouldInitializeOpenClarification_whenCreatedByEmployee() {
        MonthEndClarification clarification = employeeCreatedClarification();

        assertThat(clarification.status()).isEqualTo(MonthEndClarificationStatus.OPEN);
        assertThat(clarification.createdBy()).isEqualTo(employeeId);
        assertThat(clarification.subjectEmployeeId()).isEqualTo(employeeId);
        assertThat(clarification.createdAt()).isEqualTo(createdAt);
        assertThat(clarification.lastModifiedAt()).isEqualTo(createdAt);
        assertThat(clarification.resolvedBy()).isNull();
        assertThat(clarification.resolutionNote()).isNull();
    }

    @Test
    void create_shouldInitializeOpenClarification_whenLeadCreatesForEmployee() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                leadA, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "Please provide supporting evidence.",
                createdAt
        );

        assertThat(clarification.status()).isEqualTo(MonthEndClarificationStatus.OPEN);
        assertThat(clarification.createdBy()).isEqualTo(leadA);
        assertThat(clarification.subjectEmployeeId()).isEqualTo(employeeId);
    }

    @Test
    void create_shouldInitializeProjectLevelClarification_whenLeadCreatesWithNoSubjectEmployee() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                null,
                leadA, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "Cross-lead discussion required.",
                createdAt
        );

        assertThat(clarification.status()).isEqualTo(MonthEndClarificationStatus.OPEN);
        assertThat(clarification.subjectEmployeeId()).isNull();
        assertThat(clarification.createdBy()).isEqualTo(leadA);
    }

    @Test
    void create_shouldThrow_whenProjectLevelClarificationCreatedByNonLead() {
        ThrowableAssert.ThrowingCallable throwingCallable = () -> MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                null,
                employeeId, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "This should fail.",
                createdAt
        );

        assertThatThrownBy(throwingCallable).isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));
    }

    @Test
    void create_shouldThrowNoEligibleProjectLead_whenProjectHasNoActiveLead() {
        ThrowableAssert.ThrowingCallable throwingCallable = () -> MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                employeeId, SourceSystem.MEGA, null,
                Set.of(),
                "Nobody to ask.",
                createdAt
        );

        assertThatThrownBy(throwingCallable)
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.NO_ELIGIBLE_PROJECT_LEAD));
    }

    @Test
    void constructor_shouldThrowIllegalArgument_whenStoredClarificationBreaksInvariant() {
        ThrowableAssert.ThrowingCallable throwingCallable = () -> new MonthEndClarification(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                employeeId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadA),
                MonthEndClarificationStatus.DONE,
                "Stored text.",
                null,
                null,
                createdAt,
                null,
                createdAt
        );

        assertThatThrownBy(throwingCallable).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_shouldNotValidateCreator_whenRebuildingStoredClarification() {
        MonthEndClarification stored = new MonthEndClarification(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                null,
                employeeId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadA, leadB),
                MonthEndClarificationStatus.OPEN,
                "Stored with a creator who is no longer involved.",
                null,
                null,
                createdAt,
                null,
                createdAt
        );

        assertThat(stored.createdBy()).isEqualTo(employeeId);
    }

    @Test
    void editText_shouldUpdateTextAndLastModifiedAt_whenEditedByCreator() {
        MonthEndClarification clarification = employeeCreatedClarification();
        Instant modifiedAt = createdAt.plusSeconds(60);

        MonthEndClarification updated = clarification.editText(employeeId, "Updated follow-up text", modifiedAt);

        assertThat(updated.text()).isEqualTo("Updated follow-up text");
        assertThat(updated.lastModifiedAt()).isEqualTo(modifiedAt);
    }

    @Test
    void editText_shouldThrow_whenNonCreatorLeadAttemptsEdit() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                leadA, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "Need updated project note",
                createdAt
        );

        ThrowableAssert.ThrowingCallable throwingCallable = () -> clarification.editText(leadB, "Edited by non-creator", createdAt.plusSeconds(120));

        assertThatThrownBy(throwingCallable)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN))
                .hasMessageContaining("not allowed");
    }

    @Test
    void editText_shouldThrow_whenNonCreatorEmployeeAttemptsEdit() {
        MonthEndClarification clarification = employeeCreatedClarification();

        ThrowableAssert.ThrowingCallable throwingCallable = () -> clarification.editText(leadA, "Trying to edit", createdAt.plusSeconds(1));

        assertThatThrownBy(throwingCallable)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN))
                .hasMessageContaining("not allowed");
    }

    @Test
    void resolve_shouldStoreResolverAndOptionalResolutionNote_whenResolvedByLead() {
        MonthEndClarification clarification = employeeCreatedClarification();
        Instant resolvedAt = createdAt.plusSeconds(300);

        MonthEndClarification resolved = clarification.resolve(leadA, "Checked and fixed.", resolvedAt);

        assertThat(resolved.status()).isEqualTo(MonthEndClarificationStatus.DONE);
        assertThat(resolved.resolvedBy()).isEqualTo(leadA);
        assertThat(resolved.resolutionNote()).isEqualTo("Checked and fixed.");
        assertThat(resolved.resolvedAt()).isEqualTo(resolvedAt);
        assertThat(resolved.lastModifiedAt()).isEqualTo(resolvedAt);
    }

    @Test
    void create_shouldDefaultToInfo_whenSubjectEmployeeCreatesWithoutKind() {
        MonthEndClarification clarification = employeeCreatedInfoNote();

        assertThat(clarification.kind()).isEqualTo(MonthEndClarificationKind.INFO);
        assertThat(clarification.status()).isNull();
        assertThat(clarification.isOpen()).isFalse();
    }

    @Test
    void create_shouldDefaultToClarification_whenLeadCreatesForEmployeeWithoutKind() {
        MonthEndClarification clarification = leadCreatedClarification();

        assertThat(clarification.kind()).isEqualTo(MonthEndClarificationKind.CLARIFICATION);
        assertThat(clarification.status()).isEqualTo(MonthEndClarificationStatus.OPEN);
    }

    @Test
    void create_shouldDefaultToClarification_whenLeadCreatesProjectLevelWithoutKind() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(), month, projectId, null, leadA, SourceSystem.MEGA, null, Set.of(leadA, leadB), "Text", createdAt);

        assertThat(clarification.kind()).isEqualTo(MonthEndClarificationKind.CLARIFICATION);
    }

    @Test
    void create_shouldUseRequestedKind_whenKindIsStated() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(), month, projectId, employeeId, employeeId, SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION, Set.of(leadA, leadB), "Text", createdAt);

        assertThat(clarification.kind()).isEqualTo(MonthEndClarificationKind.CLARIFICATION);
        assertThat(clarification.status()).isEqualTo(MonthEndClarificationStatus.OPEN);
    }

    @Test
    void constructor_shouldThrowIllegalArgument_whenInfoNoteHasStatus() {
        ThrowableAssert.ThrowingCallable throwingCallable = () -> new MonthEndClarification(
                MonthEndClarificationId.generate(), month, projectId, employeeId, employeeId, SourceSystem.MEGA,
                MonthEndClarificationKind.INFO, Set.of(leadA), MonthEndClarificationStatus.OPEN, "Text",
                null, null, createdAt, null, createdAt);

        assertThatThrownBy(throwingCallable).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void constructor_shouldThrow_whenClarificationHasNoStatus() {
        ThrowableAssert.ThrowingCallable throwingCallable = () -> new MonthEndClarification(
                MonthEndClarificationId.generate(), month, projectId, employeeId, employeeId, SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION, Set.of(leadA), null, "Text",
                null, null, createdAt, null, createdAt);

        assertThatThrownBy(throwingCallable).isInstanceOf(NullPointerException.class);
    }

    @Test
    void resolve_shouldThrowNotResolvable_whenInfoNote() {
        MonthEndClarification note = employeeCreatedInfoNote();

        ThrowableAssert.ThrowingCallable throwingCallable = () -> note.resolve(leadA, null, createdAt.plusSeconds(1));

        assertThatThrownBy(throwingCallable).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.CLARIFICATION_NOT_RESOLVABLE));
        assertThat(note.canBeResolvedBy(leadA)).isFalse();
        assertThat(note.canBeResolvedBy(employeeId)).isFalse();
    }

    @Test
    void resolve_shouldAllowCreator_whenResolvingOwnClarification() {
        MonthEndClarification clarification = leadCreatedClarification();

        MonthEndClarification resolved = clarification.resolve(leadA, null, createdAt.plusSeconds(1));

        assertThat(resolved.status()).isEqualTo(MonthEndClarificationStatus.DONE);
        assertThat(resolved.resolvedBy()).isEqualTo(leadA);
    }

    @Test
    void resolve_shouldThrowForbidden_whenActorIsNotInvolved() {
        MonthEndClarification clarification = leadCreatedClarification();
        UserId stranger = UserId.of(Instancio.create(UUID.class));

        ThrowableAssert.ThrowingCallable throwingCallable = () -> clarification.resolve(stranger, null, createdAt.plusSeconds(1));

        assertThatThrownBy(throwingCallable).isInstanceOfSatisfying(DomainException.class,
                e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));
    }

    @Test
    void canBeResolvedBy_shouldReturnFalse_whenActorIsSystemActor() {
        MonthEndClarification clarification = leadCreatedClarification();

        assertThat(clarification.canBeResolvedBy(SystemActor.USER_ID)).isFalse();
    }

    @Test
    void infoNote_shouldBeEditableAndDeletableByCreatorAtAnyTime() {
        MonthEndClarification note = employeeCreatedInfoNote();

        MonthEndClarification edited = note.editText(employeeId, "Updated note", createdAt.plusSeconds(5));

        assertThat(edited.text()).isEqualTo("Updated note");
        assertThat(edited.kind()).isEqualTo(MonthEndClarificationKind.INFO);
        assertThat(note.canEditText(employeeId)).isTrue();
        assertThat(note.canDelete(employeeId)).isTrue();
        assertThat(note.canEditText(leadA)).isFalse();
        assertThat(note.canDelete(leadA)).isFalse();
    }

    @Test
    void resolve_shouldAllowCrossLeadResolution_whenLeadBResolvesLeadACreatedClarification() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                null,
                leadA, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "Cross-lead discussion.",
                createdAt
        );

        MonthEndClarification resolved = clarification.resolve(leadB, "Acknowledged.", createdAt.plusSeconds(60));

        assertThat(resolved.status()).isEqualTo(MonthEndClarificationStatus.DONE);
        assertThat(resolved.resolvedBy()).isEqualTo(leadB);
    }

    @Test
    void canEditText_shouldReturnFalse_whenSourceSystemIsZep() {
        MonthEndClarification clarification = zepCreatedClarification();

        assertThat(clarification.canEditText(leadA)).isFalse();
    }

    @Test
    void editText_shouldThrow_whenSourceSystemIsZep() {
        MonthEndClarification clarification = zepCreatedClarification();

        ThrowableAssert.ThrowingCallable throwingCallable = () -> clarification.editText(leadA, "Edited", createdAt.plusSeconds(1));

        assertThatThrownBy(throwingCallable)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN))
                .hasMessageContaining("not allowed");
    }

    @Test
    void editText_shouldThrow_whenClarificationAlreadyDone() {
        MonthEndClarification clarification = employeeCreatedClarification()
                .resolve(leadA, "Done", createdAt.plusSeconds(10));

        ThrowableAssert.ThrowingCallable throwingCallable = () -> clarification.editText(employeeId, "No longer editable", createdAt.plusSeconds(20));

        assertThatThrownBy(throwingCallable)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.CLARIFICATION_CLOSED))
                .hasMessageContaining("cannot be edited");
    }

    @Test
    void canBeResolvedBy_shouldReturnFalse_whenClarificationAlreadyDone() {
        MonthEndClarification clarification = employeeCreatedClarification()
                .resolve(leadA, "Done", createdAt.plusSeconds(10));

        assertThat(clarification.canBeResolvedBy(leadA)).isFalse();
        assertThat(clarification.canBeResolvedBy(leadB)).isFalse();
    }

    @Test
    void canDelete_shouldReturnTrue_whenActorIsCreatorAndClarificationIsOpen() {
        MonthEndClarification clarification = employeeCreatedClarification();

        assertThat(clarification.canDelete(employeeId)).isTrue();
    }

    @Test
    void canDelete_shouldReturnFalse_whenActorIsNotCreator() {
        MonthEndClarification clarification = employeeCreatedClarification();

        assertThat(clarification.canDelete(leadA)).isFalse();
    }

    @Test
    void canDelete_shouldReturnFalse_whenClarificationIsDone() {
        MonthEndClarification clarification = employeeCreatedClarification()
                .resolve(leadA, "Done", createdAt.plusSeconds(10));

        assertThat(clarification.canDelete(employeeId)).isFalse();
    }

    @Test
    void createBySystem_shouldBypassCreatorValidationAndRestrictPermissions() {
        MonthEndClarification clarification = MonthEndClarification.createBySystem(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                Set.of(leadA),
                "Auto-confirmed because employee is absent.",
                createdAt
        );

        assertThat(clarification.status()).isEqualTo(MonthEndClarificationStatus.OPEN);
        assertThat(clarification.createdBy()).isEqualTo(SystemActor.USER_ID);
        assertThat(clarification.sourceSystem()).isEqualTo(SourceSystem.MEGA);
        assertThat(clarification.canDelete(employeeId)).isFalse();
        assertThat(clarification.kind()).isEqualTo(MonthEndClarificationKind.CLARIFICATION);
        assertThat(clarification.canBeResolvedBy(employeeId)).isTrue();
        assertThat(clarification.canBeResolvedBy(SystemActor.USER_ID)).isFalse();
        assertThat(clarification.canBeResolvedBy(leadA)).isTrue();
    }

    @Test
    void requireDeletableBy_shouldPass_whenCreatorDeletesOpenClarification() {
        MonthEndClarification clarification = employeeCreatedClarification();

        assertThatCode(() -> clarification.requireDeletableBy(employeeId)).doesNotThrowAnyException();
    }

    @Test
    void requireDeletableBy_shouldPass_whenCreatorDeletesInfoNote() {
        MonthEndClarification note = employeeCreatedInfoNote();

        assertThatCode(() -> note.requireDeletableBy(employeeId)).doesNotThrowAnyException();
    }

    @Test
    void requireDeletableBy_shouldThrowClosed_whenClarificationIsDone() {
        MonthEndClarification done = employeeCreatedClarification().resolve(leadA, null, createdAt.plusSeconds(60));

        assertThatThrownBy(() -> done.requireDeletableBy(employeeId))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.CLARIFICATION_CLOSED));
    }

    @Test
    void requireDeletableBy_shouldThrowForbidden_whenActorIsNotCreator() {
        MonthEndClarification clarification = employeeCreatedClarification();

        assertThatThrownBy(() -> clarification.requireDeletableBy(leadA))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));
    }

    @Test
    void requireDeletableBy_shouldThrowForbidden_whenClarificationIsSystemCreated() {
        MonthEndClarification clarification = MonthEndClarification.createBySystem(
                MonthEndClarificationId.generate(), month, projectId, employeeId, Set.of(leadA), "System text.", createdAt);

        assertThatThrownBy(() -> clarification.requireDeletableBy(SystemActor.USER_ID))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));
    }

    @Test
    void requireDeletableBy_shouldThrowForbidden_whenInfoNoteDeletedByNonCreator() {
        MonthEndClarification note = employeeCreatedInfoNote();

        assertThatThrownBy(() -> note.requireDeletableBy(leadA))
                .isInstanceOfSatisfying(DomainException.class,
                        e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.FORBIDDEN));
    }

    private MonthEndClarification employeeCreatedClarification() {
        return MonthEndClarification.create(
                MonthEndClarificationId.generate(), month, projectId, employeeId, employeeId, SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION, Set.of(leadA, leadB), "Please verify the missing entry.", createdAt);
    }

    private MonthEndClarification employeeCreatedInfoNote() {
        return MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                employeeId, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "Waiting for feedback.",
                createdAt
        );
    }

    private MonthEndClarification leadCreatedClarification() {
        return MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                leadA, SourceSystem.MEGA, null,
                Set.of(leadA, leadB),
                "Please provide supporting evidence.",
                createdAt
        );
    }

    private MonthEndClarification zepCreatedClarification() {
        return MonthEndClarification.create(
                MonthEndClarificationId.generate(),
                month,
                projectId,
                employeeId,
                leadA,
                SourceSystem.ZEP, null,
                Set.of(leadA, leadB),
                "ZEP-imported clarification text.",
                createdAt
        );
    }
}
