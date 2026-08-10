package com.olympusprison.prisoncore.mine;

public final class MineSizeCalculator {
    private final int initialSize;
    private final int maximumSize;
    private final int maximumPrestige;

    public MineSizeCalculator(int initialSize, int maximumSize, int maximumPrestige) {
        if (initialSize < 1 || maximumSize < initialSize || maximumSize > 75 || maximumPrestige <= 0) {
            throw new IllegalArgumentException("Invalid mine size curve");
        }
        this.initialSize = initialSize;
        this.maximumSize = maximumSize;
        this.maximumPrestige = maximumPrestige;
    }

    public int sizeForPrestige(int prestige) {
        if (prestige < 0 || prestige > maximumPrestige) throw new IllegalArgumentException("Invalid Player Prestige");
        double progress = prestige / (double) maximumPrestige;
        return initialSize + (int) Math.floor((maximumSize - initialSize) * progress);
    }
}
