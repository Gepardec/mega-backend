package com.gepardec.mega.shared.adapter.outbound.mail;

import com.gepardec.mega.monthend.domain.model.ZepRawMail;
import com.gepardec.mega.monthend.domain.services.ZepMailMessageParser;
import com.gepardec.mega.notification.application.port.outbound.NotificationMailPort;
import com.gepardec.mega.notification.domain.ReminderType;
import com.gepardec.mega.notification.domain.mail.ClarificationCompletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationCreatedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationDeletedMail;
import com.gepardec.mega.notification.domain.mail.ClarificationMailContext;
import com.gepardec.mega.notification.domain.mail.MailRecipient;
import com.gepardec.mega.notification.domain.mail.ReminderMail;
import com.gepardec.mega.notification.domain.mail.ZepClarificationProcessingErrorMail;
import com.gepardec.mega.shared.domain.model.Email;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.MockMailbox;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@QuarkusTest
class QuarkusMailNotificationAdapterTest {

    private static final String PREFIX = "UNIT-TEST: ";
    private static final String DASH_URL = "http://localhost:8080/index.html";
    private static final MailRecipient ELLI = new MailRecipient(Email.of("elli@example.com"), "Elli");

    @Inject
    NotificationMailPort port;

    @Inject
    MockMailbox mailbox;

    @BeforeEach
    void clear() {
        mailbox.clear();
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "EMPLOYEE_CHECK_PROJECTTIME|Reminder: Buchungen bis heute Abend in MEGA bestätigen|Homeoffice-Zeiten in",
            "OM_CONTROL_EMPLOYEES_CONTENT|Reminder: Kontrolle Mitarbeiter|Kontrolle der Reisekosten und VME",
            "PL_PROJECT_CONTROLLING|Reminder: Projekte kontrollieren und abrechnen|Planrechnung ist zu aktualisieren",
            "OM_RELEASE|Reminder: Freigaben durchführen|Freigaben für alle Benutzer durchführen",
            "OM_ADMINISTRATIVE|Reminder: Administratives|Lohnverrechnung durchführen",
            "OM_SALARY|Reminder: Gehälter|Gehälter überweisen"
    })
    void send_shouldRenderReminderInSharedLayout(ReminderType type, String subject, String task) {
        port.send(new ReminderMail(ELLI, type));

        Mail mail = single();
        assertThat(mail.getSubject()).isEqualTo(PREFIX + subject);
        assertThat(mail.getHtml())
                .contains("<p>Hallo Elli,</p>")
                .contains("bitte folgende Tätigkeiten vornehmen:")
                .contains(task)
                .contains("<a href=\"" + DASH_URL + "\">MEGA-Dash</a>");
        assertLogoAttached(mail);
    }

    @Test
    void send_shouldRenderWikiLinkForReminderWithChecklist() {
        port.send(new ReminderMail(ELLI, ReminderType.EMPLOYEE_CHECK_PROJECTTIME));

        assertThat(single().getHtml()).contains("Checkliste laut Wiki").doesNotContain("{wikiEomUrl}");
    }

    @Test
    void send_shouldRenderClarificationCreatedWithContextCoRecipientsAndCallToAction() {
        port.send(new ClarificationCreatedMail(ELLI, context("Bitte prüfen"), List.of("Anna Lead", "Max Lead")));

        Mail mail = single();
        assertThat(mail.getSubject()).isEqualTo(PREFIX + "MEGA: Anmerkung von Tobias Employee zu Alpha");
        assertThat(mail.getHtml())
                .contains("<p>Hallo Elli,</p>")
                .contains("du hast eine Anmerkung erhalten:")
                .contains("Projekt: <b>Alpha</b>")
                .contains("Monat: <b>November 2026</b>")
                .contains("Von: <b>Tobias Employee</b>")
                .contains("Mitarbeiter:in: <b>Tobias Employee</b>")
                .contains("Anmerkung: Bitte prüfen")
                .contains("Diese Anmerkung ging auch an Anna Lead, Max Lead. Jede:r von euch kann sie erledigen.")
                .contains("<a href=\"" + DASH_URL + "\">MEGA-Dash</a>");
        assertLogoAttached(mail);
    }

    @Test
    void send_shouldOmitCoRecipientLineAndSubjectEmployee_whenSingleRecipientAndProjectLevel() {
        ClarificationMailContext projectLevel = new ClarificationMailContext(
                "Alpha", YearMonth.of(2026, 3), "Anna Lead", null, "Projektweit", false);

        port.send(new ClarificationCreatedMail(ELLI, projectLevel, List.of()));

        assertThat(single().getHtml())
                .contains("Monat: <b>März 2026</b>")
                .doesNotContain("Mitarbeiter:in")
                .doesNotContain("Jede:r von euch");
    }

    @Test
    void send_shouldRenderClarificationDeletedWithoutCallToAction() {
        port.send(new ClarificationDeletedMail(ELLI, context("Weg"), List.of("Anna Lead")));

        Mail mail = single();
        assertThat(mail.getSubject()).isEqualTo(PREFIX + "MEGA: Anmerkung von Tobias Employee zu Alpha gelöscht");
        assertThat(mail.getHtml()).contains("<p>Hallo Elli,</p>")
                .contains("eine Anmerkung wurde gelöscht:")
                .contains("Projekt: <b>Alpha</b>")
                .contains("Monat: <b>November 2026</b>")
                .contains("<p>Anmerkung: Weg</p>")
                .contains("Diese Mitteilung ging auch an Anna Lead.")
                .doesNotContain("als erledigt zu markieren")
                .doesNotContain("MEGA-Dash</a>");
        assertLogoAttached(mail);
    }

    @Test
    void send_shouldRenderClarificationCompletedWithResolverAndNote() {
        MailRecipient clara = new MailRecipient(Email.of("clara@example.com"), "Clara");

        port.send(new ClarificationCompletedMail(clara, context("Erledigt"), "Anna Lead", "gebucht auf Projekt Beta"));

        Mail mail = single();
        assertThat(mail.getSubject()).isEqualTo(PREFIX + "MEGA: Anmerkung zu Alpha erledigt");
        assertThat(mail.getHtml()).contains("<p>Hallo Clara,</p>")
                .contains("deine Anmerkung wurde von <b>Anna Lead</b> als erledigt markiert:")
                .contains("Projekt: <b>Alpha</b>")
                .contains("<p>Anmerkung: Erledigt</p>")
                .contains("Erledigt mit der Notiz: gebucht auf Projekt Beta")
                .doesNotContain("als erledigt zu markieren");
        assertLogoAttached(mail);
    }

    @Test
    void send_shouldOmitResolutionNote_whenClarificationResolvedWithoutNote() {
        MailRecipient clara = new MailRecipient(Email.of("clara@example.com"), "Clara");

        port.send(new ClarificationCompletedMail(clara, context("Erledigt"), "Anna Lead", null));

        assertThat(single().getHtml()).doesNotContain("Erledigt mit der Notiz");
    }

    @Test
    void send_shouldRenderZepProcessingErrorWithUnescapedOriginalMail() {
        port.send(new ZepClarificationProcessingErrorMail(
                ELLI, "Max Mustermann", "Fehler a < b\nzweite Zeile", "<table><tr><td>x</td></tr></table>"));

        Mail mail = single();
        assertThat(mail.getSubject()).isEqualTo(PREFIX + "MEGA: Kommentar an Max Mustermann konnte nicht verarbeitet werden");
        assertThat(mail.getHtml())
                .contains("<p>Hallo Elli,</p>")
                .contains("E-Mail an <b>Max Mustermann</b> konnte von MEGA nicht verarbeitet werden.")
                .contains("Grund: Fehler a &lt; b<br>zweite Zeile")
                .contains("<table><tr><td>x</td></tr></table>");
        assertLogoAttached(mail);
    }

    @Test
    void send_shouldKeepLineBreaksAndEscapeMarkupInClarificationText() {
        port.send(new ClarificationCreatedMail(ELLI, context("Zeile 1\nZeile 2 <a href=\"x\">&</a>"), List.of()));

        assertThat(single().getHtml())
                .contains("Zeile 1<br>Zeile 2 &lt;a href=&quot;x&quot;&gt;&amp;&lt;/a&gt;")
                .doesNotContain("<a href=\"x\">");
    }

    @Test
    void send_shouldRenderPersistedZepMarkupAsIs_whenTextIsHtml() {
        String html = "<table><tbody>"
                + "<tr><td>Ersteller-ID</td><td><div>001-mmustermann</div></td></tr>"
                + "<tr><td>Mitarbeiter</td><td><div>Mustermann, Max</div></td></tr>"
                + "<tr><td>Projekt</td><td><div>Gepardec SE-Gilde (Ein cooles Projekt)</div></td></tr>"
                + "<tr><td>Vorgang</td><td><div>Learning Friday</div></td></tr>"
                + "<tr><td>Bemerkung</td><td><div>MEGA</div></td></tr>"
                + "<tr><td><b>Anmerkung</b></td><td><b>Projekt passt nicht, bitte anpassen!</b></td></tr>"
                + "</tbody></table>";
        String text = new ZepMailMessageParser()
                .parse(new ZepRawMail("Projektzeit Fr, 03.11.2023 von 11:15 bis 12:00 (0,75 Stunden)", html))
                .entry().orElseThrow().message();

        port.send(new ClarificationDeletedMail(ELLI, zepContext(text), List.of()));

        assertThat(single().getHtml())
                .contains("<tr><td><b>Anmerkung</b></td><td><b>Projekt passt nicht, bitte anpassen!</b></td></tr>")
                .doesNotContain("&lt;");
    }

    private ClarificationMailContext context(String text) {
        return new ClarificationMailContext("Alpha", YearMonth.of(2026, 11), "Tobias Employee", "Tobias Employee", text, false);
    }

    private ClarificationMailContext zepContext(String html) {
        return new ClarificationMailContext("Alpha", YearMonth.of(2026, 11), "Tobias Employee", "Tobias Employee", html, true);
    }

    private Mail single() {
        List<Mail> sent = mailbox.getMailsSentTo(ELLI.email().value());
        if (sent.isEmpty()) {
            sent = mailbox.getMailsSentTo("clara@example.com");
        }
        assertThat(sent).hasSize(1);
        return sent.getFirst();
    }

    private void assertLogoAttached(Mail mail) {
        assertThat(mail.getAttachments()).hasSize(1);
        assertThat(mail.getAttachments().getFirst().getContentId()).isEqualTo("<LogoMEGAdash@gepardec.com>");
        assertThat(mail.getHtml()).contains("cid:LogoMEGAdash@gepardec.com");
    }
}
