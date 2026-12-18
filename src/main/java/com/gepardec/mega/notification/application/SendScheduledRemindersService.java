package com.gepardec.mega.notification.application;

import com.gepardec.mega.notification.application.port.inbound.SendScheduledRemindersCommand;
import com.gepardec.mega.notification.application.port.inbound.SendScheduledRemindersUseCase;
import com.gepardec.mega.notification.application.port.outbound.NotificationMailPort;
import com.gepardec.mega.notification.domain.ReminderType;
import com.gepardec.mega.notification.domain.mail.MailRecipient;
import com.gepardec.mega.notification.domain.mail.ReminderMail;
import com.gepardec.mega.notification.domain.service.ReminderSchedulePolicy;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class SendScheduledRemindersService implements SendScheduledRemindersUseCase {

    private final ReminderSchedulePolicy reminderSchedulePolicy;
    private final UserRepository userRepository;
    private final NotificationMailPort notificationMailPort;

    @Inject
    public SendScheduledRemindersService(
            ReminderSchedulePolicy reminderSchedulePolicy,
            UserRepository userRepository,
            NotificationMailPort notificationMailPort
    ) {
        this.reminderSchedulePolicy = reminderSchedulePolicy;
        this.userRepository = userRepository;
        this.notificationMailPort = notificationMailPort;
    }

    @Override
    public void execute(SendScheduledRemindersCommand command) {

        Set<ReminderType> dueReminders = reminderSchedulePolicy.getRemindersForDate(command.date());
        if (dueReminders.isEmpty()) {
            Log.infof("No scheduled reminders due on %s", command.date());
            return;
        }

        int sentCount = 0;
        for (ReminderType reminderType : dueReminders) {
            List<User> recipients = userRepository.findByRole(reminderType.targetRole()).stream()
                    .filter(user -> user.isActiveOn(command.date()))
                    .toList();
            if (recipients.isEmpty()) {
                Log.warnf("No active users found for reminder %s and role %s", reminderType, reminderType.targetRole());
                continue;
            }

            for (User recipient : recipients) {
                notificationMailPort.send(new ReminderMail(
                        new MailRecipient(recipient.email(), recipient.name().firstname()),
                        reminderType
                ));
                sentCount++;
            }
        }

        Log.infof(
                "Sent %d scheduled reminder mail(s) on %s for %s",
                sentCount,
                command.date(),
                dueReminders.stream().map(ReminderType::name).collect(Collectors.joining(", "))
        );
    }
}
