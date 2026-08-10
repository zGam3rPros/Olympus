package com.olympusprison.prisoncore.progression.rank;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;

public final class RankCostCalculator {
    private static final MathContext PRECISION = MathContext.DECIMAL128;
    private final BigDecimal baseCost;
    private final BigDecimal growthPerRank;

    public RankCostCalculator(BigInteger baseCost, BigDecimal growthPerRank) {
        this.baseCost = new BigDecimal(baseCost);
        this.growthPerRank = growthPerRank;
        if (baseCost.signum() <= 0 || growthPerRank.compareTo(BigDecimal.ONE) <= 0) {
            throw new IllegalArgumentException("Rank cost formula requires positive growth");
        }
    }

    public BigInteger costToNext(char currentRank) {
        int index = rankIndex(currentRank);
        if (currentRank == 'Z') return BigInteger.ZERO;
        return baseCost.multiply(growthPerRank.pow(index, PRECISION), PRECISION)
            .setScale(0, RoundingMode.CEILING).toBigIntegerExact();
    }

    static int rankIndex(char rank) {
        if (rank < 'A' || rank > 'Z') throw new IllegalArgumentException("Rank must be A-Z");
        return rank - 'A';
    }
}
