package com.gepardec.mega.monthend.application.port.outbound;

import com.gepardec.mega.monthend.domain.model.ZepRawMail;

import java.util.List;

public interface ZepMailboxPort {

    List<ZepRawMail> fetchUnreadMessages();
}
