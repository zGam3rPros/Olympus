package com.olympusprison.prisoncore.pickaxe.enchant;

import java.math.BigInteger;
import org.bukkit.Material;

public record PickaxeEnchantDefinition(String key, String displayName, Material material,
                                       int maximumLevel, BigInteger targetMaximumCost, double costExponent,
                                       int requiredPrestige, int requiredLevel, String description) {
    public BigInteger costAt(int level) {
        if (level < 0 || level >= maximumLevel) return BigInteger.ZERO;
        double denominator = Math.pow(maximumLevel, costExponent);
        double weight = (Math.pow(level + 1D, costExponent) - Math.pow(level, costExponent)) / denominator;
        return new java.math.BigDecimal(targetMaximumCost).multiply(java.math.BigDecimal.valueOf(weight),
            java.math.MathContext.DECIMAL128).setScale(0, java.math.RoundingMode.CEILING).toBigIntegerExact()
            .max(BigInteger.ONE);
    }

    public boolean unlocked(int prestige, int level) {
        return prestige > requiredPrestige || prestige == requiredPrestige && level >= requiredLevel;
    }
}
