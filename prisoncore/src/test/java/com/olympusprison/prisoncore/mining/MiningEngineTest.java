package com.olympusprison.prisoncore.mining;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.UUID;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MiningEngineTest {
    private final MiningEngine engine = new MiningEngine(BigInteger.valueOf(1_000), BigInteger.ONE, BigInteger.ONE);

    @Test
    void calculatesAutoSellWithEveryMultiplier() {
        MiningContext context = new MiningContext(UUID.randomUUID(), 10,
            new BigDecimal("2"), new BigDecimal("3"), new BigDecimal("1.5"),
            new BigDecimal("1.25"), new BigDecimal("2"), BigDecimal.ONE);
        MiningResult result = engine.calculate(context);
        assertEquals(BigInteger.valueOf(225_000), result.money());
        assertEquals(BigInteger.TEN, result.pickaxeXp());
        assertEquals(BigInteger.TEN, result.tokens());
    }

    @Test
    void simulatesTenMillionBlocksWithoutMinecraftObjects() {
        MiningResult result = engine.calculate(new MiningContext(UUID.randomUUID(), 10_000_000,
            BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE));
        assertEquals(new BigInteger("10000000000"), result.money());
        assertEquals(BigInteger.valueOf(10_000_000), result.pickaxeXp());
        assertEquals(BigInteger.valueOf(10_000_000), result.tokens());
    }

    @Test
    void tokenFinderUsesOwnerApprovedTwentyToSixtyPercentRange() {
        MiningEngine deterministic = new MiningEngine(BigInteger.valueOf(1_000), BigInteger.ONE,
            BigInteger.ZERO, .20D, .60D, () -> .30D, PickaxeProcBalance.defaults());
        MiningContext noFinder = context(Map.of(), Map.of());
        MiningContext maximumFinder = context(Map.of("TOKEN_FINDER", 1000), Map.of());
        assertEquals(BigInteger.ZERO, deterministic.calculate(noFinder).tokens());
        assertEquals(BigInteger.TEN, deterministic.calculate(maximumFinder).tokens());
    }

    @Test
    void tokenGreedAndMasteryIncreaseTokenProcReward() {
        MiningEngine deterministic = new MiningEngine(BigInteger.valueOf(1_000), BigInteger.ONE,
            BigInteger.ZERO, .20D, .60D, () -> 0D, PickaxeProcBalance.defaults());
        MiningContext context = context(Map.of("TOKEN_FINDER", 1000, "TOKEN_GREED", 1000),
            Map.of("TOKEN_MASTERY", 5));
        assertEquals(BigInteger.valueOf(100), deterministic.calculate(context).tokens());
    }

    @Test
    void maximumTokenFinderAndGreedPayFiveTokensPerSuccessfulBlockWithoutMastery() {
        MiningEngine deterministic = new MiningEngine(BigInteger.valueOf(1_000), BigInteger.ONE,
            BigInteger.ZERO, .20D, .60D, () -> 0D, PickaxeProcBalance.defaults());
        MiningContext context = context(Map.of("TOKEN_FINDER", 1000, "TOKEN_GREED", 1000), Map.of());
        assertEquals(BigInteger.valueOf(50), deterministic.calculate(context).tokens());
    }

    @Test
    void overclockAppliesApprovedXpCurve() {
        MiningEngine deterministic = new MiningEngine(BigInteger.valueOf(1_000), BigInteger.TEN,
            BigInteger.ZERO, .20D, .60D, () -> 1D, PickaxeProcBalance.defaults());
        assertEquals(BigInteger.valueOf(180), deterministic.calculate(
            context(Map.of(), Map.of("OVERCLOCK", 5))).pickaxeXp());
    }

    private MiningContext context(Map<String, Integer> enchants, Map<String, Integer> perks) {
        return new MiningContext(UUID.randomUUID(), 10, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE,
            BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, enchants, perks);
    }
}
