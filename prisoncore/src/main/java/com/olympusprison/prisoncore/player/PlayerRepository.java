package com.olympusprison.prisoncore.player;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface PlayerRepository {
    CompletableFuture<PlayerProfile> loadOrCreate(UUID uuid, String username, long seasonId);

    CompletableFuture<Void> save(PlayerProfile profile);
}
