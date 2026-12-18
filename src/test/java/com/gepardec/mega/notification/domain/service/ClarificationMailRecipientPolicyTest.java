package com.gepardec.mega.notification.domain.service;

import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.YearMonth;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ClarificationMailRecipientPolicyTest {

    private static final MonthEndClarificationKind INFO = MonthEndClarificationKind.INFO;
    private static final MonthEndClarificationKind CLARIFICATION = MonthEndClarificationKind.CLARIFICATION;
    private static final Instant CREATED_AT = Instant.parse("2026-03-31T08:00:00Z");
    private static final Instant RESOLVED_AT = Instant.parse("2026-03-31T09:00:00Z");

    private final UserId employee = UserId.of(Instancio.create(UUID.class));
    private final UserId anna = UserId.of(Instancio.create(UUID.class));
    private final UserId max = UserId.of(Instancio.create(UUID.class));
    private final UserId lea = UserId.of(Instancio.create(UUID.class));

    private final ClarificationMailRecipientPolicy policy = new ClarificationMailRecipientPolicy();

    @Test
    void creationRecipients_shouldBeEmpty_whenKindIsInfoCreatedByEmployee() {
        assertThat(policy.creationRecipients(clarification(INFO, SourceSystem.MEGA, employee, employee, Set.of(anna, max)))).isEmpty();
    }

    @Test
    void creationRecipients_shouldBeEmpty_whenKindIsInfoCreatedByLead() {
        assertThat(policy.creationRecipients(clarification(INFO, SourceSystem.MEGA, anna, employee, Set.of(anna, max)))).isEmpty();
    }

    @Test
    void creationRecipients_shouldBeAllLeads_whenEmployeeCreatesClarification() {
        assertThat(policy.creationRecipients(clarification(CLARIFICATION, SourceSystem.MEGA, employee, employee, Set.of(anna, max))))
                .containsExactlyInAnyOrder(anna, max);
    }

    @Test
    void creationRecipients_shouldBeSubjectEmployee_whenLeadCreatesForEmployee() {
        assertThat(policy.creationRecipients(clarification(CLARIFICATION, SourceSystem.MEGA, anna, employee, Set.of(anna, max))))
                .containsExactly(employee);
    }

    @Test
    void creationRecipients_shouldBeOtherLeads_whenLeadCreatesProjectLevelClarification() {
        assertThat(policy.creationRecipients(clarification(CLARIFICATION, SourceSystem.MEGA, anna, null, Set.of(anna, max, lea))))
                .containsExactlyInAnyOrder(max, lea);
    }

    @Test
    void creationRecipients_shouldBeEmpty_whenOnlyLeadCreatesProjectLevelClarification() {
        assertThat(policy.creationRecipients(clarification(CLARIFICATION, SourceSystem.MEGA, anna, null, Set.of(anna)))).isEmpty();
    }

    @Test
    void creationRecipients_shouldExcludeCreator_whenSubjectEmployeeIsAlsoLead() {
        assertThat(policy.creationRecipients(clarification(CLARIFICATION, SourceSystem.MEGA, anna, anna, Set.of(anna, max))))
                .containsExactly(max);
    }

    @Test
    void creationRecipients_shouldBeEmpty_whenClarificationComesFromZep() {
        assertThat(policy.creationRecipients(clarification(CLARIFICATION, SourceSystem.ZEP, anna, employee, Set.of(anna, max)))).isEmpty();
    }

    @Test
    void deletionRecipients_shouldBeSubjectEmployee_whenZepClarificationIsDeleted() {
        assertThat(policy.deletionRecipients(clarification(CLARIFICATION, SourceSystem.ZEP, anna, employee, Set.of(anna, max))))
                .containsExactly(employee);
    }

    @Test
    void deletionRecipients_shouldBeAllLeads_whenEmployeeDeletesClarification() {
        assertThat(policy.deletionRecipients(clarification(CLARIFICATION, SourceSystem.MEGA, employee, employee, Set.of(anna, max))))
                .containsExactlyInAnyOrder(anna, max);
    }

    @Test
    void deletionRecipients_shouldBeOtherLeads_whenLeadDeletesProjectLevelClarification() {
        assertThat(policy.deletionRecipients(clarification(CLARIFICATION, SourceSystem.MEGA, anna, null, Set.of(anna, max))))
                .containsExactly(max);
    }

    @Test
    void deletionRecipients_shouldBeEmpty_whenKindIsInfo() {
        assertThat(policy.deletionRecipients(clarification(INFO, SourceSystem.MEGA, employee, employee, Set.of(anna, max)))).isEmpty();
    }

    @Test
    void resolutionRecipient_shouldBeCreator_whenSomeoneElseResolves() {
        MonthEndClarification resolved = clarification(CLARIFICATION, SourceSystem.MEGA, employee, employee, Set.of(anna, max))
                .resolve(anna, null, RESOLVED_AT);

        assertThat(policy.resolutionRecipient(resolved)).hasValue(employee);
    }

    @Test
    void resolutionRecipient_shouldBeEmpty_whenCreatorResolvesOwnClarification() {
        MonthEndClarification resolved = clarification(CLARIFICATION, SourceSystem.MEGA, employee, employee, Set.of(anna, max))
                .resolve(employee, null, RESOLVED_AT);

        assertThat(policy.resolutionRecipient(resolved)).isEmpty();
    }

    @Test
    void resolutionRecipient_shouldBeEmpty_whenCreatorIsSystemActor() {
        MonthEndClarification resolved = MonthEndClarification.createBySystem(
                        MonthEndClarificationId.generate(), YearMonth.of(2026, 3), ProjectId.of(Instancio.create(UUID.class)),
                        employee, Set.of(anna, max), "System text.", CREATED_AT)
                .resolve(anna, null, RESOLVED_AT);

        assertThat(resolved.createdBy()).isEqualTo(SystemActor.USER_ID);
        assertThat(policy.resolutionRecipient(resolved)).isEmpty();
    }

    @Test
    void resolutionRecipient_shouldBeEmpty_whenKindIsInfo() {
        assertThat(policy.resolutionRecipient(clarification(INFO, SourceSystem.MEGA, employee, employee, Set.of(anna, max)))).isEmpty();
    }

    private MonthEndClarification clarification(
            MonthEndClarificationKind kind,
            SourceSystem sourceSystem,
            UserId creator,
            UserId subjectEmployee,
            Set<UserId> leads
    ) {
        return MonthEndClarification.create(
                MonthEndClarificationId.generate(), YearMonth.of(2026, 3), ProjectId.of(Instancio.create(UUID.class)),
                subjectEmployee, creator, sourceSystem, kind, leads, "Some text.", CREATED_AT);
    }
}
