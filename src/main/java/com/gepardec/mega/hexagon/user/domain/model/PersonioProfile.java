package com.gepardec.mega.hexagon.user.domain.model;

public record PersonioProfile(
        String guildLead,
        String internalProjectLead,
        boolean hasCompanyCreditCard
) {
}
