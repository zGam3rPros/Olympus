package com.olympusprison.prisoncore.vip;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.olympusprison.prisoncore.mining.MiningResult;
import com.olympusprison.prisoncore.player.AccountData;
import com.olympusprison.prisoncore.player.PlayerSettings;
import com.olympusprison.prisoncore.player.VipTier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.Instant;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VipServiceTest {
    @Test
    void luckPermsTierCanActivateZeusAndApplyApprovedCeiling() {
        VipService service = service();
        AccountData account = account(VipTier.NONE, null);
        VipTier tier = service.activeTier(account, permission -> permission.equals("olympus.vip.zeus"));
        MiningResult result = service.applyMiningBenefits(tier,
            new MiningResult(1, BigInteger.valueOf(100), BigInteger.valueOf(100),
                BigInteger.valueOf(100), Map.of(), Map.of()));
        assertEquals(VipTier.ZEUS, tier);
        assertEquals(BigInteger.valueOf(120), result.money());
        assertEquals(BigInteger.valueOf(110), result.tokens());
        assertEquals(BigInteger.valueOf(110), result.pickaxeXp());
    }

    @Test
    void expiredStoredVipFallsBackToNone() {
        VipService service = service();
        assertEquals(VipTier.NONE, service.activeTier(account(VipTier.HADES, Instant.EPOCH)));
    }

    private static VipService service() {
        EnumMap<VipTier, VipBenefits> values = new EnumMap<>(VipTier.class);
        for (VipTier tier : VipTier.values()) values.put(tier, new VipBenefits(
            tier == VipTier.ZEUS ? new BigDecimal("1.20") : BigDecimal.ONE,
            tier == VipTier.ZEUS ? new BigDecimal("1.10") : BigDecimal.ONE,
            tier == VipTier.ZEUS ? new BigDecimal("1.10") : BigDecimal.ONE, 1, 1));
        return new VipService(values);
    }

    private static AccountData account(VipTier tier, Instant expires) {
        return new AccountData(UUID.randomUUID(), "Tester", tier, expires, Set.of(), PlayerSettings.defaults());
    }
}
