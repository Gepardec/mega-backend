package com.gepardec.mega.hexagon.shared.application.configuration;

import io.quarkus.runtime.Startup;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * Describes the running build and records when this instance started.
 */
@Startup
@ApplicationScoped
public class BuildInfo {

    @Inject
    Clock clock;

    @Inject
    @ConfigProperty(name = "mega.info.build.version")
    String version;

    @Inject
    @ConfigProperty(name = "mega.info.build.date")
    Instant buildDate;

    @Inject
    @ConfigProperty(name = "mega.info.git.commit")
    String commit;

    @Inject
    @ConfigProperty(name = "mega.info.git.branch")
    String branch;

    private OffsetDateTime startedAt;

    @PostConstruct
    void init() {
        startedAt = OffsetDateTime.now(clock);
    }

    public String getVersion() {
        return version;
    }

    public OffsetDateTime getBuildDate() {
        return buildDate.atOffset(ZoneOffset.UTC);
    }

    public String getCommit() {
        return commit;
    }

    public String getBranch() {
        return branch;
    }

    public OffsetDateTime getStartedAt() {
        return startedAt;
    }
}
