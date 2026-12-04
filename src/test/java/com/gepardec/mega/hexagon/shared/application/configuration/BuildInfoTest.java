package com.gepardec.mega.hexagon.shared.application.configuration;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class BuildInfoTest {

    @Test
    void getBuildDate_shouldConvertTheBuildInstantToUtc() {
        BuildInfo buildInfo = new BuildInfo();
        buildInfo.buildDate = Instant.parse("2026-03-04T10:15:30Z");

        assertThat(buildInfo.getBuildDate().getOffset()).isEqualTo(ZoneOffset.UTC);
        assertThat(buildInfo.getBuildDate().toInstant()).isEqualTo(Instant.parse("2026-03-04T10:15:30Z"));
    }

    @Test
    void init_shouldTakeStartedAtFromTheClock() {
        Instant now = Instant.parse("2026-03-05T08:00:00Z");
        BuildInfo buildInfo = new BuildInfo();
        buildInfo.clock = Clock.fixed(now, ZoneId.of("Europe/Vienna"));

        buildInfo.init();

        assertThat(buildInfo.getStartedAt().toInstant()).isEqualTo(now);
    }
}
