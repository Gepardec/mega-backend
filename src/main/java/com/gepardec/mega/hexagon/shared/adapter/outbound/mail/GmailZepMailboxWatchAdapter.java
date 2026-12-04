package com.gepardec.mega.hexagon.shared.adapter.outbound.mail;

import com.gepardec.mega.hexagon.monthend.application.port.outbound.ZepMailboxWatchPort;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;
import com.google.api.services.gmail.model.WatchRequest;
import com.google.auth.http.HttpCredentialsAdapter;
import com.google.auth.oauth2.GoogleCredentials;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.List;

@ApplicationScoped
public class GmailZepMailboxWatchAdapter implements ZepMailboxWatchPort {

    private static final String LABEL_FILTER_BEHAVIOR = "INCLUDE";

    private final String serviceAccountKey;
    private final String applicationName;
    private final String workspaceUser;
    private final List<String> labelFilter;
    private final String topicName;

    @Inject
    public GmailZepMailboxWatchAdapter(
            @ConfigProperty(name = "mega.google.service-account-key") String serviceAccountKey,
            @ConfigProperty(name = "mega.google.gmail.api.application-name") String applicationName,
            @ConfigProperty(name = "mega.google.gmail.api.workspace-user") String workspaceUser,
            @ConfigProperty(name = "mega.google.gmail.api.label-filter") List<String> labelFilter,
            @ConfigProperty(name = "mega.google.pubsub.topic") String topicName
    ) {
        this.serviceAccountKey = serviceAccountKey;
        this.applicationName = applicationName;
        this.workspaceUser = workspaceUser;
        this.labelFilter = labelFilter;
        this.topicName = topicName;
    }

    @Override
    public void watch() {
        Log.info("Starting the Gmail watch for the ZEP mailbox");
        try {
            Gmail gmail = buildGmailClient();

            WatchRequest watchRequest = new WatchRequest();
            watchRequest.setLabelFilterBehavior(LABEL_FILTER_BEHAVIOR);
            watchRequest.setLabelIds(labelFilter);
            watchRequest.setTopicName(topicName);

            gmail.users().watch(workspaceUser, watchRequest).execute();
        } catch (IOException | GeneralSecurityException e) {
            throw new IllegalStateException("Gmail watch for the ZEP mailbox failed", e);
        }
        Log.info("Gmail watch for the ZEP mailbox started");
    }

    private Gmail buildGmailClient() throws IOException, GeneralSecurityException {
        GoogleCredentials credentials = GoogleCredentials
                .fromStream(new ByteArrayInputStream(serviceAccountKey.getBytes(StandardCharsets.UTF_8)))
                .createScoped(Collections.singleton(GmailScopes.GMAIL_READONLY))
                .createDelegated(workspaceUser);

        return new Gmail.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                GsonFactory.getDefaultInstance(),
                new HttpCredentialsAdapter(credentials)
        ).setApplicationName(applicationName).build();
    }
}
