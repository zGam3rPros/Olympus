package com.olympusprison.prisoncore.player;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;

public final class PlayerService {
    private final PlayerRepository repository;
    private final Executor executor;
    private final long activeSeasonId;
    private final Map<UUID, PlayerProfile> onlineProfiles = new ConcurrentHashMap<>();

    public PlayerService(PlayerRepository repository, Executor executor, long activeSeasonId) {
        this.repository = repository;
        this.executor = executor;
        this.activeSeasonId = activeSeasonId;
    }

    public CompletableFuture<PlayerProfile> load(UUID uuid, String username) {
        return repository.loadOrCreate(uuid, username, activeSeasonId)
            .thenApplyAsync(profile -> {
                onlineProfiles.put(uuid, profile);
                return profile;
            }, executor);
    }

    public Optional<PlayerProfile> findOnline(UUID uuid) {
        return Optional.ofNullable(onlineProfiles.get(uuid));
    }

    public CompletableFuture<Void> unload(UUID uuid) {
        PlayerProfile profile = onlineProfiles.remove(uuid);
        return profile == null ? CompletableFuture.completedFuture(null) : repository.save(profile);
    }

    public CompletableFuture<Void> flushAll() {
        CompletableFuture<?>[] saves = onlineProfiles.values().stream()
            .map(repository::save)
            .toArray(CompletableFuture[]::new);
        return CompletableFuture.allOf(saves);
    }

    public CompletableFuture<Void> save(PlayerProfile profile) {
        return repository.save(profile);
    }
}
