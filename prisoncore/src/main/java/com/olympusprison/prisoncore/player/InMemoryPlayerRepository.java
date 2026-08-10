package com.olympusprison.prisoncore.player;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public final class InMemoryPlayerRepository implements PlayerRepository {
    private final Map<UUID, PlayerProfile> profiles = new ConcurrentHashMap<>();

    @Override
    public CompletableFuture<PlayerProfile> loadOrCreate(UUID uuid, String username, long seasonId) {
        PlayerProfile profile = profiles.computeIfAbsent(uuid, ignored -> new PlayerProfile(
            new AccountData(uuid, username, VipTier.NONE, null, java.util.Set.of(), PlayerSettings.defaults()),
            SeasonData.initial(seasonId)
        ));
        AccountData account = profile.accountData();
        if (!account.username().equals(username)) {
            profile.replaceAccountData(
                new AccountData(uuid, username, account.vipTier(), account.vipExpiresAt(),
                    account.persistentTitles(), account.settings()),
                ProfileSection.ACCOUNT
            );
        }
        return CompletableFuture.completedFuture(profile);
    }

    @Override
    public CompletableFuture<Void> save(PlayerProfile profile) {
        profiles.put(profile.uuid(), profile);
        profile.markClean(profile.dirtySectionsSnapshot());
        return CompletableFuture.completedFuture(null);
    }
}
