package com.gepardec.mega.user.application;

import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.inbound.ReleaseDateUpdate;
import com.gepardec.mega.user.application.port.inbound.UpdateReleaseDatesCommand;
import com.gepardec.mega.user.application.port.inbound.UpdateReleaseDatesResult;
import com.gepardec.mega.user.application.port.inbound.UpdateReleaseDatesUseCase;
import com.gepardec.mega.user.application.port.outbound.ZepEmployeePort;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@ApplicationScoped
// No transaction: ZEP calls fan out via Mutiny, and a propagated JTA context races with commit.
@Transactional(Transactional.TxType.NEVER)
public class UpdateReleaseDatesService implements UpdateReleaseDatesUseCase {

    private final UserRepository userRepository;
    private final ZepEmployeePort zepEmployeePort;
    private final ReleaseDatePersister releaseDatePersister;

    @Inject
    public UpdateReleaseDatesService(
            UserRepository userRepository,
            ZepEmployeePort zepEmployeePort,
            ReleaseDatePersister releaseDatePersister
    ) {
        this.userRepository = userRepository;
        this.zepEmployeePort = zepEmployeePort;
        this.releaseDatePersister = releaseDatePersister;
    }

    @Override
    public UpdateReleaseDatesResult execute(UpdateReleaseDatesCommand command) {
        if (command.updates().isEmpty()) {
            return new UpdateReleaseDatesResult(List.of());
        }

        LinkedHashSet<UserId> failedUserIds = new LinkedHashSet<>();

        // Resolve users on the calling thread: the fan-out below may run its mapper on I/O threads.
        Set<UserId> requestedUserIds = command.updates().stream()
                .map(ReleaseDateUpdate::userId)
                .collect(Collectors.toSet());
        Map<UserId, User> usersById = userRepository.findByIds(requestedUserIds).stream()
                .collect(Collectors.toMap(User::id, Function.identity(), (first, second) -> first));

        List<ReleaseDateUpdate> updatesToSend = new ArrayList<>();
        for (ReleaseDateUpdate update : command.updates()) {
            User user = usersById.get(update.userId());
            if (user == null) {
                Log.warnf("Skipping release-date update for unknown userId=%s", update.userId().value());
                failedUserIds.add(update.userId());
            } else if (user.zepUsername() == null || user.zepUsername().value().isBlank()) {
                Log.errorf("Skipping release-date update because zepUsername is missing for userId=%s", user.id().value());
                failedUserIds.add(update.userId());
            } else {
                updatesToSend.add(update);
            }
        }

        List<ZepUpdateOutcome> outcomes = Multi.createFrom().iterable(updatesToSend)
                .onItem().transformToUniAndMerge(update -> updateInZep(update, usersById.get(update.userId())))
                .collect().asList()
                .await().indefinitely();

        List<User> usersToPersist = new ArrayList<>();

        for (ZepUpdateOutcome outcome : outcomes) {
            if (!outcome.success()) {
                failedUserIds.add(outcome.update().userId());
                continue;
            }

            usersToPersist.add(outcome.user().withReleaseDate(outcome.update().releaseDate()));
        }

        for (User user : usersToPersist) {
            persistReleaseDate(user, failedUserIds);
        }

        return new UpdateReleaseDatesResult(List.copyOf(failedUserIds));
    }

    private Uni<ZepUpdateOutcome> updateInZep(ReleaseDateUpdate update, User user) {
        ZepUsername zepUsername = user.zepUsername();

        LocalDate releaseDate = update.releaseDate();
        return zepEmployeePort.updateReleaseDate(zepUsername, releaseDate)
                .replaceWith(ZepUpdateOutcome.success(update, user))
                .onFailure().recoverWithItem(throwable -> {
                    Log.errorf(
                            throwable,
                            "Failed to update release date in ZEP for userId=%s zepUsername=%s releaseDate=%s",
                            user.id().value(),
                            zepUsername.value(),
                            releaseDate
                    );
                    return ZepUpdateOutcome.failed(update);
                });
    }

    private void persistReleaseDate(User user, LinkedHashSet<UserId> failedUserIds) {
        try {
            releaseDatePersister.save(user);
        } catch (RuntimeException exception) {
            Log.errorf(
                    exception,
                    "Failed to persist release date locally for userId=%s releaseDate=%s",
                    user.id().value(),
                    user.releaseDate()
            );
            failedUserIds.add(user.id());
        }
    }

    private record ZepUpdateOutcome(
            ReleaseDateUpdate update,
            User user,
            boolean success
    ) {

        static ZepUpdateOutcome success(ReleaseDateUpdate update, User user) {
            return new ZepUpdateOutcome(update, user, true);
        }

        static ZepUpdateOutcome failed(ReleaseDateUpdate update) {
            return new ZepUpdateOutcome(update, null, false);
        }
    }
}
