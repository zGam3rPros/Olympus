package com.olympusprison.prisoncore.progression.rank;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class RankMultiplierCalculator {
    private final double rankA;
    private final double rankZ;

    public RankMultiplierCalculator(BigDecimal rankA, BigDecimal rankZ) {
        this.rankA = rankA.doubleValue();
        this.rankZ = rankZ.doubleValue();
        if (this.rankA < 1 || this.rankZ < this.rankA) {
            throw new IllegalArgumentException("Rank multipliers must increase from at least 1x");
        }
    }

    public BigDecimal multiplier(char rank) {
        int index = RankCostCalculator.rankIndex(rank);
        double interpolated = rankA * Math.pow(rankZ / rankA, index / 25.0);
        return BigDecimal.valueOf(interpolated).setScale(6, RoundingMode.HALF_UP);
    }
}
