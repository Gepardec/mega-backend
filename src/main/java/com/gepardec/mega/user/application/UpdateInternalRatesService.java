package com.gepardec.mega.user.application;

import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.inbound.InternalRateUpdate;
import com.gepardec.mega.user.application.port.inbound.UpdateInternalRatesCommand;
import com.gepardec.mega.user.application.port.inbound.UpdateInternalRatesUseCase;
import com.gepardec.mega.user.application.port.outbound.ZepEmployeePort;
import com.gepardec.mega.user.domain.error.UnknownUsersException;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import io.smallrye.mutiny.Multi;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
// No transaction: ZEP calls fan out via Mutiny, and a propagated JTA context races with commit.
@Transactional(Transactional.TxType.NEVER)
public class UpdateInternalRatesService implements UpdateInternalRatesUseCase {

    private final UserRepository userRepository;
    private final ZepEmployeePort zepEmployeePort;

    @Inject
    public UpdateInternalRatesService(UserRepository userRepository, ZepEmployeePort zepEmployeePort) {
        this.userRepository = userRepository;
        this.zepEmployeePort = zepEmployeePort;
    }

    @Override
    public void execute(UpdateInternalRatesCommand command) {
        List<InternalRateUpdate> sanitizedUpdates = sanitize(command.updates());
        if (sanitizedUpdates.isEmpty()) {
            return;
        }

        Set<ZepUsername> requestedUsernames = sanitizedUpdates.stream()
                .map(InternalRateUpdate::zepUsername)
                .collect(Collectors.toSet());

        Set<ZepUsername> knownUsernames = userRepository.findByZepUsernames(requestedUsernames).stream()
                .map(User::zepUsername)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<ZepUsername> unknownUsers = requestedUsernames.stream()
                .filter(username -> !knownUsernames.contains(username))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        if (!unknownUsers.isEmpty()) {
            throw new UnknownUsersException(unknownUsers);
        }

        Multi.createFrom().iterable(sanitizedUpdates)
                .onItem().transformToUniAndMerge(update -> zepEmployeePort.updateHourlyRate(
                        update.zepUsername(),
                        update.hourlyRate(),
                        update.effectiveFrom()
                ))
                .collect().asList()
                .await().indefinitely();
    }

    private List<InternalRateUpdate> sanitize(List<InternalRateUpdate> updates) {
        return updates.stream()
                .filter(Objects::nonNull)
                .toList();
    }
}
