package com.olympusprison.prisoncore.mine;

import com.olympusprison.prisoncore.player.PlayerProfile;
import java.util.concurrent.CompletableFuture;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MineService {
    private final MineRepository repository;
    private final int resetThresholdPercent;
    private final Map<UUID, MineRegion> cache = new ConcurrentHashMap<>();

    public MineService(MineRepository repository, int resetThresholdPercent) {
        this.repository = repository;
        this.resetThresholdPercent = resetThresholdPercent;
    }

    public CompletableFuture<MineRegion> loadOrAllocate(PlayerProfile profile) {
        return repository.loadOrAllocate(profile.seasonData().seasonId(), profile.uuid(),
            profile.seasonData().playerPrestige()).thenApply(region -> {
                cache.put(profile.uuid(), region);
                return region;
            });
    }

    public boolean isValidMiningBlock(MineRegion region, String world, int x, int y, int z) {
        return region.state() == MineState.READY && region.contains(world, x, y, z);
    }

    public Optional<MineRegion> findCached(UUID owner) {
        return Optional.ofNullable(cache.get(owner));
    }

    public void replaceCached(MineRegion region) {
        cache.put(region.owner(), region);
    }

    public MineConsumption consumeBlock(UUID owner) {
        return consumeBlocks(owner, 1);
    }

    public MineConsumption consumeBlocks(UUID owner, int amount) {
        final MineConsumption[] result = new MineConsumption[1];
        cache.computeIfPresent(owner, (ignored, region) -> {
            if (region.state() != MineState.READY || region.remainingBlocks() <= 0) {
                result[0] = new MineConsumption(region, false);
                return region;
            }
            int consumed = Math.max(0, Math.min(amount, region.remainingBlocks()));
            MineRegion updated = region.withRemainingBlocks(region.remainingBlocks() - consumed);
            int threshold = Math.max(1, updated.totalBlocks() * resetThresholdPercent / 100);
            boolean reset = updated.remainingBlocks() <= threshold;
            if (reset) updated = updated.withState(MineState.RESETTING);
            result[0] = new MineConsumption(updated, reset);
            return updated;
        });
        return result[0];
    }

    public CompletableFuture<Void> persist(MineRegion region) {
        replaceCached(region);
        return repository.saveRuntimeState(region);
    }

    public record MineConsumption(MineRegion region, boolean resetRequired) {}
}
