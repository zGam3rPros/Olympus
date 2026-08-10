package com.olympusprison.prisoncore.progression.playerprestige;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class PlayerPrestigeMultiplierCalculator {
    private final int maximumPrestige;
    private final double prestigeZero;
    private final double prestigeMaximum;

    public PlayerPrestigeMultiplierCalculator(int maximumPrestige, BigDecimal prestigeZero,
                                              BigDecimal prestigeMaximum) {
        this.maximumPrestige = maximumPrestige;
        this.prestigeZero = prestigeZero.doubleValue();
        this.prestigeMaximum = prestigeMaximum.doubleValue();
    }

    public BigDecimal multiplier(int prestige) {
        if (prestige < 0 || prestige > maximumPrestige) throw new IllegalArgumentException("Invalid Player Prestige");
        double value = prestigeZero * Math.pow(prestigeMaximum / prestigeZero,
            prestige / (double) maximumPrestige);
        return BigDecimal.valueOf(value).setScale(6, RoundingMode.HALF_UP);
    }
}
