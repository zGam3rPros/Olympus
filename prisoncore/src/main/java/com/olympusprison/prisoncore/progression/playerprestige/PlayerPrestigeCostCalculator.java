package com.olympusprison.prisoncore.progression.playerprestige;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;

public final class PlayerPrestigeCostCalculator {
    private final BigInteger baseCost;
    private final BigDecimal growth;

    public PlayerPrestigeCostCalculator(BigInteger baseCost, BigDecimal growth) {
        if (baseCost.signum() <= 0 || growth.compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalArgumentException("Invalid Player Prestige cost curve");
        }
        this.baseCost = baseCost;
        this.growth = growth;
    }

    public BigInteger costForNext(int currentPrestige) {
        if (currentPrestige < 0) throw new IllegalArgumentException("Prestige cannot be negative");
        return new BigDecimal(baseCost).multiply(growth.pow(currentPrestige, MathContext.DECIMAL128))
            .setScale(0, RoundingMode.CEILING).toBigIntegerExact();
    }
}
