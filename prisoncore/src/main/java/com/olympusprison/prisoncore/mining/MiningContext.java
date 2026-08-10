package com.olympusprison.prisoncore.mining;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.Map;

public record MiningContext(UUID playerId, int blocksDestroyed, BigDecimal fortuneMultiplier,
                            BigDecimal rankMultiplier, BigDecimal prestigeMultiplier,
                            BigDecimal permanentMultiplier, BigDecimal boosterMultiplier,
                            BigDecimal globalMultiplier, Map<String, Integer> enchants,
                            Map<String, Integer> perks) {
    public MiningContext {
        if (playerId == null || blocksDestroyed <= 0) throw new IllegalArgumentException("A valid mining actor and blocks are required");
        validate(fortuneMultiplier); validate(rankMultiplier); validate(prestigeMultiplier);
        validate(permanentMultiplier); validate(boosterMultiplier); validate(globalMultiplier);
        enchants = enchants == null ? Map.of() : Map.copyOf(enchants);
        perks = perks == null ? Map.of() : Map.copyOf(perks);
    }

    public MiningContext(UUID playerId, int blocksDestroyed, BigDecimal fortuneMultiplier,
                         BigDecimal rankMultiplier, BigDecimal prestigeMultiplier,
                         BigDecimal permanentMultiplier, BigDecimal boosterMultiplier,
                         BigDecimal globalMultiplier) {
        this(playerId, blocksDestroyed, fortuneMultiplier, rankMultiplier, prestigeMultiplier,
            permanentMultiplier, boosterMultiplier, globalMultiplier, Map.of(), Map.of());
    }

    private static void validate(BigDecimal multiplier) {
        if (multiplier == null || multiplier.signum() <= 0) throw new IllegalArgumentException("Mining multipliers must be positive");
    }
}
