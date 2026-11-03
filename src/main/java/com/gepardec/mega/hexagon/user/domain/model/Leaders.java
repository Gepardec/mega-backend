package com.gepardec.mega.hexagon.user.domain.model;

public record Leaders(
        String internalProjectLead,
        String guildLead
) {

    public static Leaders none() {
        return new Leaders(null, null);
    }

    public static Leaders of(PersonioProfile profile) {
        return new Leaders(profile.internalProjectLead(), profile.guildLead());
    }
}
