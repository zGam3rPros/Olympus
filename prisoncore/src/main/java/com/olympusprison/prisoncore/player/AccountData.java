package com.olympusprison.prisoncore.player;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record AccountData(
    UUID uuid,
    String username,
    VipTier vipTier,
    Instant vipExpiresAt,
    Set<String> persistentTitles,
    PlayerSettings settings
) {
    public AccountData {
        persistentTitles = Set.copyOf(persistentTitles);
    }
}
