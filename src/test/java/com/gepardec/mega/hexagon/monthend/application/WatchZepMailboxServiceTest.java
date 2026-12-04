package com.gepardec.mega.hexagon.monthend.application;

import com.gepardec.mega.hexagon.monthend.application.port.outbound.ZepMailboxWatchPort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class WatchZepMailboxServiceTest {

    @Mock
    ZepMailboxWatchPort zepMailboxWatchPort;

    @InjectMocks
    WatchZepMailboxService service;

    @Test
    void watch_shouldCallPortOnce() {
        service.execute();

        verify(zepMailboxWatchPort).watch();
    }

    @Test
    void watch_shouldPropagatePortException() {
        IllegalStateException failure = new IllegalStateException("watch rejected");
        doThrow(failure).when(zepMailboxWatchPort).watch();

        assertThatThrownBy(() -> service.execute()).isSameAs(failure);
    }
}
