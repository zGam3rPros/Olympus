package com.olympusprison.prisoncore.pickaxe.mining;

import com.olympusprison.prisoncore.mining.MiningResult;
import com.olympusprison.prisoncore.player.PickaxeData;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

public final class PickaxeProcStateService {
    private final Map<UUID, State> states = new ConcurrentHashMap<>();

    public MiningResult apply(UUID player, PickaxeData pickaxe, MiningResult result) {
        long now = System.currentTimeMillis();
        State state = states.getOrDefault(player, State.EMPTY);
        BigInteger tokenDuration = result.specialRewards().get("START_TOKEN_STORM");
        BigInteger keyDuration = result.specialRewards().get("START_KEY_STORM");
        BigInteger boostProc = result.specialRewards().get("LUCKY_MINING_BOOST");
        if (tokenDuration != null) state = state.withTokenStorm(now + tokenDuration.longValue() * 1000L);
        if (keyDuration != null) state = state.withKeyStorm(now + keyDuration.longValue() * 1000L);
        if (boostProc != null) state = state.withMoneyBoost(now + 15_000L);
        if (!state.equals(State.EMPTY)) states.put(player, state);

        BigInteger money = result.money();
        BigInteger tokens = result.tokens();
        Map<String, BigInteger> keys = new HashMap<>(result.keys());
        if (state.moneyBoostUntil() > now) money = new BigDecimal(money).multiply(new BigDecimal("1.25"))
            .setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
        if (state.tokenStormUntil() > now) {
            int storm = pickaxe.enchants().getOrDefault("TOKEN_STORM", 0);
            int mastery = pickaxe.perks().getOrDefault("TOKEN_MASTERY", 0);
            long perBlock = Math.max(2L, Math.round((2D + storm / 200D) * (1D + mastery * .20D)));
            tokens = tokens.add(BigInteger.valueOf(perBlock).multiply(BigInteger.valueOf(result.blocksDestroyed())));
        }
        if (state.keyStormUntil() > now) {
            int storm = pickaxe.enchants().getOrDefault("KEY_STORM", 0);
            double chance = .04D + storm / 1000D * .16D;
            for (int i = 0; i < result.blocksDestroyed(); i++) if (ThreadLocalRandom.current().nextDouble() < chance) {
                double roll = ThreadLocalRandom.current().nextDouble();
                String key = roll < .70D ? "MORTAL" : roll < .96D ? "HERO"
                    : roll < .9995D ? "DEMIGOD" : "OLYMPIAN";
                keys.merge(key, BigInteger.ONE, BigInteger::add);
            }
        }
        if (state.expired(now)) states.remove(player, state);
        return new MiningResult(result.blocksDestroyed(), money, tokens, result.pickaxeXp(), keys,
            result.specialRewards());
    }

    private record State(long tokenStormUntil, long keyStormUntil, long moneyBoostUntil) {
        private static final State EMPTY = new State(0L, 0L, 0L);
        State withTokenStorm(long until) { return new State(Math.max(tokenStormUntil, until), keyStormUntil, moneyBoostUntil); }
        State withKeyStorm(long until) { return new State(tokenStormUntil, Math.max(keyStormUntil, until), moneyBoostUntil); }
        State withMoneyBoost(long until) { return new State(tokenStormUntil, keyStormUntil, Math.max(moneyBoostUntil, until)); }
        boolean expired(long now) { return tokenStormUntil <= now && keyStormUntil <= now && moneyBoostUntil <= now; }
    }
}
