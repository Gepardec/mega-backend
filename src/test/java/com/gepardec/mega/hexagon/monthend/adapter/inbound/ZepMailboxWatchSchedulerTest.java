package com.gepardec.mega.hexagon.monthend.adapter.inbound;

import com.gepardec.mega.hexagon.monthend.application.port.inbound.WatchZepMailboxUseCase;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.runtime.configuration.ConfigUtils;
import io.quarkus.scheduler.Scheduled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class ZepMailboxWatchSchedulerTest {

    @Mock
    WatchZepMailboxUseCase watchZepMailboxUseCase;

    @InjectMocks
    ZepMailboxWatchScheduler scheduler;

    @Test
    void onStartup_shouldWatchMailbox_whenProdProfileIsActive() {
        try (MockedStatic<ConfigUtils> configUtils = Mockito.mockStatic(ConfigUtils.class)) {
            configUtils.when(() -> ConfigUtils.isProfileActive("prod")).thenReturn(true);

            scheduler.onStartup(new StartupEvent());

            verify(watchZepMailboxUseCase).execute();
        }
    }

    @Test
    void onStartup_shouldNotWatchMailbox_whenProdProfileIsNotActive() {
        try (MockedStatic<ConfigUtils> configUtils = Mockito.mockStatic(ConfigUtils.class)) {
            configUtils.when(() -> ConfigUtils.isProfileActive("prod")).thenReturn(false);

            scheduler.onStartup(new StartupEvent());

            verifyNoInteractions(watchZepMailboxUseCase);
        }
    }

    @Test
    void onStartup_shouldNotRethrow_whenWatchFails() {
        try (MockedStatic<ConfigUtils> configUtils = Mockito.mockStatic(ConfigUtils.class)) {
            configUtils.when(() -> ConfigUtils.isProfileActive("prod")).thenReturn(true);
            doThrow(new IllegalStateException("watch rejected")).when(watchZepMailboxUseCase).execute();

            assertThatCode(() -> scheduler.onStartup(new StartupEvent())).doesNotThrowAnyException();
        }
    }

    @Test
    void renewWatch_shouldWatchMailbox() {
        scheduler.renewWatch();

        verify(watchZepMailboxUseCase).execute();
    }

    @Test
    void renewWatch_shouldNotRethrow_whenWatchFails() {
        doThrow(new IllegalStateException("watch rejected")).when(watchZepMailboxUseCase).execute();

        assertThatCode(() -> scheduler.renewWatch()).doesNotThrowAnyException();
    }

    @Test
    void renewWatch_shouldBeScheduledDailyAtSix() throws Exception {
        Scheduled scheduled = ZepMailboxWatchScheduler.class.getDeclaredMethod("renewWatch")
                .getAnnotation(Scheduled.class);

        assertThat(scheduled.cron()).isEqualTo("0 0 6 * * ? *");
    }
}
