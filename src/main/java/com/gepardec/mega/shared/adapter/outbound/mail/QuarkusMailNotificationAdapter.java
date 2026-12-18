package com.gepardec.mega.shared.adapter.outbound.mail;

import com.gepardec.mega.notification.application.port.outbound.NotificationMailPort;
import com.gepardec.mega.notification.domain.ReminderType;
import com.gepardec.mega.notification.domain.mail.ClarificationCompletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationCreatedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationDeletedMail;
import com.gepardec.mega.notification.domain.mail.NotificationMail;
import com.gepardec.mega.notification.domain.mail.ReminderMail;
import com.gepardec.mega.notification.domain.mail.ZepClarificationProcessingErrorMail;
import com.google.common.net.MediaType;
import io.quarkus.logging.Log;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import io.quarkus.qute.CheckedTemplate;
import io.quarkus.qute.TemplateInstance;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.apache.commons.io.IOUtils;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.InputStream;
import java.util.Optional;

@ApplicationScoped
public class QuarkusMailNotificationAdapter implements NotificationMailPort {

    private static final String LOGO_RESOURCE_PATH = "img/logo.png";

    @CheckedTemplate(basePath = "mail", defaultName = CheckedTemplate.HYPHENATED_ELEMENT_NAME)
    static class Templates {
        static native TemplateInstance reminder(ReminderMail mail, String megaDashUrl, String wikiEomUrl);

        static native TemplateInstance clarificationCreated(ClarificationCreatedMail mail, String megaDashUrl);

        static native TemplateInstance clarificationDeleted(ClarificationDeletedMail mail);

        static native TemplateInstance clarificationCompleted(ClarificationCompletedMail mail);

        static native TemplateInstance zepClarificationProcessingError(ZepClarificationProcessingErrorMail mail);
    }

    private final Mailer mailer;
    private final Optional<String> subjectPrefix;
    private final String megaWikiEomUrl;
    private final String megaDashUrl;

    @Inject
    public QuarkusMailNotificationAdapter(
            Mailer mailer,
            @ConfigProperty(name = "mega.mail.subject-prefix") Optional<String> subjectPrefix,
            @ConfigProperty(name = "mega.wiki.eom-url") String megaWikiEomUrl,
            @ConfigProperty(name = "mega.dash-url") String megaDashUrl
    ) {
        this.mailer = mailer;
        this.subjectPrefix = subjectPrefix;
        this.megaWikiEomUrl = megaWikiEomUrl;
        this.megaDashUrl = megaDashUrl;
    }

    @Override
    public void send(NotificationMail mail) {
        String subject = subjectPrefix.orElse("") + subjectOf(mail);
        String body = render(mail).render();

        mailer.send(Mail.withHtml(mail.recipient().email().value(), subject, body)
                .addInlineAttachment("logo.png", readLogo(), MediaType.PNG.type(), "<LogoMEGAdash@gepardec.com>"));
        Log.infof("Notification %s sent to %s.", mail.getClass().getSimpleName(), mail.recipient().email().value());
    }

    private TemplateInstance render(NotificationMail mail) {
        return switch (mail) {
            case ReminderMail m -> Templates.reminder(m, megaDashUrl, megaWikiEomUrl);
            case ClarificationCreatedMail m -> Templates.clarificationCreated(m, megaDashUrl);
            case ClarificationDeletedMail m -> Templates.clarificationDeleted(m);
            case ClarificationCompletedMail m -> Templates.clarificationCompleted(m);
            case ZepClarificationProcessingErrorMail m -> Templates.zepClarificationProcessingError(m);
        };
    }

    private static String subjectOf(NotificationMail mail) {
        return switch (mail) {
            case ReminderMail m -> reminderSubject(m.type());
            case ClarificationCreatedMail m -> "MEGA: Anmerkung von %s zu %s".formatted(m.context().creatorName(), m.context().projectName());
            case ClarificationDeletedMail m -> "MEGA: Anmerkung von %s zu %s gelöscht".formatted(m.context().creatorName(), m.context().projectName());
            case ClarificationCompletedMail m -> "MEGA: Anmerkung zu %s erledigt".formatted(m.context().projectName());
            case ZepClarificationProcessingErrorMail m -> "MEGA: Kommentar an %s konnte nicht verarbeitet werden".formatted(m.originalRecipient());
        };
    }

    private static String reminderSubject(ReminderType type) {
        return switch (type) {
            case EMPLOYEE_CHECK_PROJECTTIME -> "Reminder: Buchungen bis heute Abend in MEGA bestätigen";
            case OM_CONTROL_EMPLOYEES_CONTENT -> "Reminder: Kontrolle Mitarbeiter";
            case PL_PROJECT_CONTROLLING -> "Reminder: Projekte kontrollieren und abrechnen";
            case OM_RELEASE -> "Reminder: Freigaben durchführen";
            case OM_ADMINISTRATIVE -> "Reminder: Administratives";
            case OM_SALARY -> "Reminder: Gehälter";
        };
    }

    private byte[] readLogo() {
        try (InputStream inputStream = QuarkusMailNotificationAdapter.class.getClassLoader().getResourceAsStream(LOGO_RESOURCE_PATH)) {
            if (inputStream == null) {
                throw new IllegalStateException("Could not read logo resource '%s'".formatted(LOGO_RESOURCE_PATH));
            }
            return IOUtils.toByteArray(inputStream);
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot read logo resource '%s'".formatted(LOGO_RESOURCE_PATH), exception);
        }
    }
}
