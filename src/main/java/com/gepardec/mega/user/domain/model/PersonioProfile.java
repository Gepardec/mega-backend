package com.gepardec.mega.user.domain.model;

public record PersonioProfile(
        String guildLead,
        String internalProjectLead,
        boolean hasCompanyCreditCard
) {
}
