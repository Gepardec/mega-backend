package com.gepardec.mega.notification.application.port.outbound;

import com.gepardec.mega.notification.domain.mail.NotificationMail;

public interface NotificationMailPort {

    void send(NotificationMail mail);
}
