package com.olympusprison.prisoncore.mine;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryMineRepository implements MineRepository {
    private final Map<Key, MineRegion> mines = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();
    private final MineGrid grid;
    private final MineSizeCalculator sizes;

    public InMemoryMineRepository(MineGrid grid, MineSizeCalculator sizes) {
        this.grid = grid;
        this.sizes = sizes;
    }

    @Override
    public CompletableFuture<MineRegion> loadOrAllocate(long seasonId, UUID owner, int playerPrestige) {
        MineRegion region = mines.computeIfAbsent(new Key(seasonId, owner), ignored -> {
            long index = sequence.getAndIncrement();
            MineGrid.Cell cell = grid.cell(index);
            int size = sizes.sizeForPrestige(playerPrestige);
            int total = size * size * size;
            return new MineRegion(index + 1, seasonId, owner, "mines_world", cell.cellX(), cell.cellZ(),
                cell.centerX(), cell.centerY(), cell.centerZ(), size, size, size, total,
                "DEFAULT", "DEFAULT", MineState.ALLOCATED, false);
        });
        return CompletableFuture.completedFuture(region);
    }

    @Override
    public CompletableFuture<Void> saveRuntimeState(MineRegion region) {
        mines.put(new Key(region.seasonId(), region.owner()), region);
        return CompletableFuture.completedFuture(null);
    }

    private record Key(long seasonId, UUID owner) {}
}
