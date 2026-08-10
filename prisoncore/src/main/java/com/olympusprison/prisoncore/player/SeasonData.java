package com.olympusprison.prisoncore.player;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Map;

public record SeasonData(
    long seasonId,
    char rank,
    int playerPrestige,
    BigInteger money,
    BigInteger tokens,
    BigDecimal permanentMultiplier,
    Map<String, BigInteger> keys,
    PickaxeData pickaxe,
    BigInteger blocksMined,
    BigInteger keysFound,
    int tutorialStep,
    boolean tutorialCompleted
) {
    public SeasonData {
        if (rank < 'A' || rank > 'Z') {
            throw new IllegalArgumentException("Rank must be A-Z");
        }
        keys = Map.copyOf(keys);
    }

    public static SeasonData initial(long seasonId) {
        return new SeasonData(
            seasonId,
            'A',
            0,
            BigInteger.ZERO,
            BigInteger.ZERO,
            BigDecimal.ONE,
            Map.of(),
            PickaxeData.initial(),
            BigInteger.ZERO,
            BigInteger.ZERO,
            0,
            false
        );
    }
}
