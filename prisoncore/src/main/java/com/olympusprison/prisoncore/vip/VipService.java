package com.olympusprison.prisoncore.vip;

import com.olympusprison.prisoncore.mining.MiningResult;
import com.olympusprison.prisoncore.player.AccountData;
import com.olympusprison.prisoncore.player.VipTier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Predicate;

public final class VipService {
    private final Map<VipTier, VipBenefits> benefits;

    public VipService(Map<VipTier, VipBenefits> benefits) {
        this.benefits = Map.copyOf(new EnumMap<>(benefits));
    }

    public VipTier activeTier(AccountData account) {
        return account.vipTier() != VipTier.NONE
            && (account.vipExpiresAt() == null || account.vipExpiresAt().isAfter(Instant.now()))
            ? account.vipTier() : VipTier.NONE;
    }

    public VipBenefits benefits(AccountData account) {
        return benefits.get(activeTier(account));
    }

    public VipTier activeTier(AccountData account, Predicate<String> permissionCheck) {
        VipTier stored = activeTier(account);
        if (permissionCheck.test("olympus.vip.zeus")) return VipTier.ZEUS;
        if (permissionCheck.test("olympus.vip.hades")) return higher(stored, VipTier.HADES);
        if (permissionCheck.test("olympus.vip.poseidon")) return higher(stored, VipTier.POSEIDON);
        if (permissionCheck.test("olympus.vip.semi_dios")) return higher(stored, VipTier.SEMI_DIOS);
        return stored;
    }

    public MiningResult applyMiningBenefits(AccountData account, MiningResult result) {
        return applyMiningBenefits(activeTier(account), result);
    }

    public MiningResult applyMiningBenefits(VipTier tier, MiningResult result) {
        VipBenefits value = benefits.get(tier);
        return new MiningResult(result.blocksDestroyed(), multiply(result.money(), value.moneyMultiplier()),
            multiply(result.tokens(), value.tokenMultiplier()),
            multiply(result.pickaxeXp(), value.pickaxeXpMultiplier()), result.keys(), result.specialRewards());
    }

    private static VipTier higher(VipTier first, VipTier second) {
        return first.ordinal() >= second.ordinal() ? first : second;
    }

    private static BigInteger multiply(BigInteger value, BigDecimal multiplier) {
        return new BigDecimal(value).multiply(multiplier).setScale(0, RoundingMode.FLOOR).toBigIntegerExact();
    }
}
