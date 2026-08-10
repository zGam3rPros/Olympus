package com.olympusprison.prisoncore.mine;

public final class MineGrid {
    private final int columns;
    private final int spacing;
    private final int centerY;

    public MineGrid(int columns, int spacing, int centerY) {
        if (columns <= 0 || spacing < 75) throw new IllegalArgumentException("Mine cells must reserve the maximum mine size");
        this.columns = columns;
        this.spacing = spacing;
        this.centerY = centerY;
    }

    public Cell cell(long index) {
        if (index < 0 || index > Integer.MAX_VALUE) throw new IllegalArgumentException("Invalid mine allocation index");
        int cellX = (int) (index % columns);
        int cellZ = (int) (index / columns);
        return new Cell(cellX, cellZ, Math.multiplyExact(cellX, spacing), centerY,
            Math.multiplyExact(cellZ, spacing));
    }

    public record Cell(int cellX, int cellZ, int centerX, int centerY, int centerZ) {}
}
