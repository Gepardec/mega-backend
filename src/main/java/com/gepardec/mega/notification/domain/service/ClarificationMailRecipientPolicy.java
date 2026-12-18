package com.gepardec.mega.notification.domain.service;

import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.model.UserId;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Decides who is mailed about a clarification. Only clarifications of kind
 * {@link MonthEndClarificationKind#CLARIFICATION} are mailed, and the actor who caused the event never is.
 */
@ApplicationScoped
public class ClarificationMailRecipientPolicy {

    /**
     * Clarifications created from ZEP mails are not mailed again, because ZEP has already mailed the employee.
     */
    public Set<UserId> creationRecipients(MonthEndClarification clarification) {
        Objects.requireNonNull(clarification, "clarification must not be null");
        if (clarification.sourceSystem() == SourceSystem.ZEP) {
            return Set.of();
        }
        return involvedPartiesExceptCreator(clarification);
    }

    /**
     * A deleted clarification notifies the parties a creation mail would have gone to, ZEP-sourced ones included.
     */
    public Set<UserId> deletionRecipients(MonthEndClarification clarification) {
        Objects.requireNonNull(clarification, "clarification must not be null");
        return involvedPartiesExceptCreator(clarification);
    }

    public Optional<UserId> resolutionRecipient(MonthEndClarification clarification) {
        Objects.requireNonNull(clarification, "clarification must not be null");
        UserId creator = clarification.createdBy();
        if (clarification.kind() == MonthEndClarificationKind.INFO
                || SystemActor.USER_ID.equals(creator)
                || creator.equals(clarification.resolvedBy())) {
            return Optional.empty();
        }
        return Optional.of(creator);
    }

    private Set<UserId> involvedPartiesExceptCreator(MonthEndClarification clarification) {
        if (clarification.kind() == MonthEndClarificationKind.INFO) {
            return Set.of();
        }

        UserId creator = clarification.createdBy();
        UserId subjectEmployeeId = clarification.subjectEmployeeId();
        Set<UserId> recipients = creator.equals(subjectEmployeeId) || subjectEmployeeId == null
                ? clarification.eligibleProjectLeadIds()
                : Set.of(subjectEmployeeId);
        return recipients.stream()
                .filter(recipient -> !recipient.equals(creator))
                .collect(Collectors.toUnmodifiableSet());
    }
}
