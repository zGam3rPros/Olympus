package com.olympusprison.prisoncore.mining;

import java.math.BigInteger;
import java.util.Map;

public record MiningResult(int blocksDestroyed, BigInteger money, BigInteger tokens,
                           BigInteger pickaxeXp, Map<String, BigInteger> keys,
                           Map<String, BigInteger> specialRewards) {
    public MiningResult {
        if (blocksDestroyed <= 0 || money.signum() < 0 || tokens.signum() < 0 || pickaxeXp.signum() < 0) {
            throw new IllegalArgumentException("Mining results cannot be empty or negative");
        }
        keys = Map.copyOf(keys);
        specialRewards = Map.copyOf(specialRewards);
    }
}
