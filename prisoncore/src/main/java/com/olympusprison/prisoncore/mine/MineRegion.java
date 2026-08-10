package com.olympusprison.prisoncore.mine;

import java.util.UUID;

public record MineRegion(long id, long seasonId, UUID owner, String worldName,
                         int cellX, int cellZ, int centerX, int centerY, int centerZ,
                         int sizeX, int sizeY, int sizeZ, int remainingBlocks,
                         String paletteKey, String themeKey, MineState state, boolean publicAccess) {
    public MineRegion {
        if (id <= 0 || seasonId <= 0 || owner == null || worldName == null || worldName.isBlank()) {
            throw new IllegalArgumentException("Mine identity is required");
        }
        if (sizeX < 1 || sizeX > 75 || sizeY < 1 || sizeY > 75 || sizeZ < 1 || sizeZ > 75) {
            throw new IllegalArgumentException("Mine dimensions must be between 1 and 75");
        }
        int volume = Math.multiplyExact(Math.multiplyExact(sizeX, sizeY), sizeZ);
        if (remainingBlocks < 0 || remainingBlocks > volume) {
            throw new IllegalArgumentException("Invalid remaining block count");
        }
    }

    public int minX() { return centerX - sizeX / 2; }
    public int minY() { return centerY - sizeY / 2; }
    public int minZ() { return centerZ - sizeZ / 2; }
    public int maxX() { return minX() + sizeX - 1; }
    public int maxY() { return minY() + sizeY - 1; }
    public int maxZ() { return minZ() + sizeZ - 1; }
    public int totalBlocks() { return Math.multiplyExact(Math.multiplyExact(sizeX, sizeY), sizeZ); }

    public boolean contains(String world, int x, int y, int z) {
        return worldName.equals(world) && x >= minX() && x <= maxX()
            && y >= minY() && y <= maxY() && z >= minZ() && z <= maxZ();
    }

    public MineRegion withState(MineState value) {
        return new MineRegion(id, seasonId, owner, worldName, cellX, cellZ, centerX, centerY, centerZ,
            sizeX, sizeY, sizeZ, remainingBlocks, paletteKey, themeKey, value, publicAccess);
    }

    public MineRegion withRemainingBlocks(int value) {
        return new MineRegion(id, seasonId, owner, worldName, cellX, cellZ, centerX, centerY, centerZ,
            sizeX, sizeY, sizeZ, value, paletteKey, themeKey, state, publicAccess);
    }

    public MineRegion withCubicSize(int size) {
        int total = Math.multiplyExact(Math.multiplyExact(size, size), size);
        return new MineRegion(id, seasonId, owner, worldName, cellX, cellZ, centerX, centerY, centerZ,
            size, size, size, total, paletteKey, themeKey, MineState.RESETTING, publicAccess);
    }
}
