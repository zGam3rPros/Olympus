package com.olympusprison.prisoncore.mine;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MineDomainTest {
    private final MineSizeCalculator sizes = new MineSizeCalculator(35, 75, 100);
    private final MineGrid grid = new MineGrid(1000, 96, 64);

    @Test
    void sizeProgressesFromThirtyFiveToSeventyFive() {
        assertEquals(35, sizes.sizeForPrestige(0));
        assertEquals(55, sizes.sizeForPrestige(50));
        assertEquals(75, sizes.sizeForPrestige(100));
    }

    @Test
    void regionBoundsContainExactlyTheirVolume() {
        MineRegion region = regionAt(0);
        assertTrue(region.contains("mines_world", region.minX(), region.minY(), region.minZ()));
        assertTrue(region.contains("mines_world", region.maxX(), region.maxY(), region.maxZ()));
        assertFalse(region.contains("mines_world", region.maxX() + 1, region.centerY(), region.centerZ()));
        assertFalse(region.contains("world", region.centerX(), region.centerY(), region.centerZ()));
        assertEquals(35 * 35 * 35, region.totalBlocks());
    }

    @Test
    void reservedCellsNeverOverlapAtMaximumMineSize() {
        MineGrid.Cell first = grid.cell(0);
        MineGrid.Cell second = grid.cell(1);
        MineRegion a = region(first, 1, 75);
        MineRegion b = region(second, 2, 75);
        assertTrue(a.maxX() < b.minX());
    }

    @Test
    void allocatorReturnsSameMineAndUniqueCells() {
        InMemoryMineRepository repository = new InMemoryMineRepository(grid, sizes);
        UUID owner = UUID.randomUUID();
        MineRegion first = repository.loadOrAllocate(1, owner, 0).join();
        MineRegion again = repository.loadOrAllocate(1, owner, 100).join();
        assertEquals(first, again);

        var cells = new HashSet<String>();
        IntStream.range(0, 100).forEach(i -> {
            MineRegion mine = repository.loadOrAllocate(1, UUID.randomUUID(), 0).join();
            assertTrue(cells.add(mine.cellX() + ":" + mine.cellZ()));
        });
    }

    private MineRegion regionAt(long index) {
        return region(grid.cell(index), index + 1, 35);
    }

    private MineRegion region(MineGrid.Cell cell, long id, int size) {
        return new MineRegion(id, 1, UUID.randomUUID(), "mines_world", cell.cellX(), cell.cellZ(),
            cell.centerX(), cell.centerY(), cell.centerZ(), size, size, size, size * size * size,
            "DEFAULT", "DEFAULT", MineState.ALLOCATED, false);
    }
}
