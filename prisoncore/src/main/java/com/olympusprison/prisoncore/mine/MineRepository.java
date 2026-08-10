package com.olympusprison.prisoncore.mine;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface MineRepository {
    CompletableFuture<MineRegion> loadOrAllocate(long seasonId, UUID owner, int playerPrestige);

    CompletableFuture<Void> saveRuntimeState(MineRegion region);
}
