package com.olympusprison.prisoncore.player;

import java.math.BigInteger;
import java.util.Map;

public record PickaxeData(
    int level,
    BigInteger xp,
    int prestige,
    int unspentPrestigePoints,
    Map<String, Integer> enchants,
    Map<String, Integer> perks,
    String selectedDestructiveEnchant,
    BigInteger blocksMined,
    boolean freeRespecAvailable
) {
    public PickaxeData {
        enchants = Map.copyOf(enchants);
        perks = Map.copyOf(perks);
        if (selectedDestructiveEnchant != null && !selectedDestructiveEnchant.equals("EXPLOSIVE")
                && !selectedDestructiveEnchant.equals("EXCAVATION"))
            throw new IllegalArgumentException("Invalid destructive enchant selection");
        if (blocksMined == null || blocksMined.signum() < 0) throw new IllegalArgumentException("Invalid pickaxe blocks");
    }

    public PickaxeData(int level, BigInteger xp, int prestige, int unspentPrestigePoints,
                       Map<String, Integer> enchants, Map<String, Integer> perks) {
        this(level, xp, prestige, unspentPrestigePoints, enchants, perks, null, BigInteger.ZERO, false);
    }

    public static PickaxeData initial() {
        return new PickaxeData(1, BigInteger.ZERO, 0, 0, Map.of(), Map.of(), null, BigInteger.ZERO, false);
    }
}
