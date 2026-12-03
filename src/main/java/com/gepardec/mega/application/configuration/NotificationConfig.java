package com.gepardec.mega.application.configuration;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class NotificationConfig {

    @Inject
    @ConfigProperty(name = "mega.mail.subject-prefix")
    Optional<String> subjectPrefix;

    @Inject
    @ConfigProperty(name = "mega.dash-url")
    String megaDashUrl;

    @Inject
    @ConfigProperty(name = "mega.mail.reminder.om")
    List<String> omMailAddresses;

    public Optional<String> getSubjectPrefix() {
        return subjectPrefix;
    }

    public String getMegaDashUrl() {
        return megaDashUrl;
    }

    public List<String> getOmMailAddresses() {
        return omMailAddresses;
    }
}
