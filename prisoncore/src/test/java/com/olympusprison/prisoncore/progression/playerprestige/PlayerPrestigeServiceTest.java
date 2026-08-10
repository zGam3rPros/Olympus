package com.olympusprison.prisoncore.progression.playerprestige;

import static org.junit.jupiter.api.Assertions.assertEquals;
import com.olympusprison.prisoncore.player.AccountData;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerSettings;
import com.olympusprison.prisoncore.player.SeasonData;
import com.olympusprison.prisoncore.player.VipTier;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PlayerPrestigeServiceTest {
    private final PlayerPrestigeCostCalculator costs = new PlayerPrestigeCostCalculator(
        BigInteger.valueOf(500), new BigDecimal("1.22"));
    private final PlayerPrestigeMultiplierCalculator multipliers =
        new PlayerPrestigeMultiplierCalculator(100, BigDecimal.ONE, new BigDecimal("12"));
    private final PlayerPrestigeService service = new PlayerPrestigeService(100, costs, multipliers);

    @Test
    void prestigeResetsOnlyRankAndMoney() {
        PlayerProfile profile = profile('Z', 0, BigInteger.valueOf(900));
        var before = profile.seasonData();
        PlayerPrestigeResult result = service.prestige(profile);
        var after = profile.seasonData();
        assertEquals(PlayerPrestigeResult.Status.SUCCESS, result.status());
        assertEquals('A', after.rank());
        assertEquals(1, after.playerPrestige());
        assertEquals(BigInteger.ZERO, after.money());
        assertEquals(before.tokens(), after.tokens());
        assertEquals(before.keys(), after.keys());
        assertEquals(before.pickaxe(), after.pickaxe());
        assertEquals(before.blocksMined(), after.blocksMined());
    }

    @Test
    void rankZAndCostAreBothRequired() {
        assertEquals(PlayerPrestigeResult.Status.RANK_Z_REQUIRED,
            service.prestige(profile('Y', 0, BigInteger.valueOf(900))).status());
        assertEquals(PlayerPrestigeResult.Status.INSUFFICIENT_FUNDS,
            service.prestige(profile('Z', 0, BigInteger.valueOf(499))).status());
    }

    @Test
    void costGrowsGeometrically() {
        assertEquals(BigInteger.valueOf(500), costs.costForNext(0));
        assertEquals(BigInteger.valueOf(610), costs.costForNext(1));
    }

    private static PlayerProfile profile(char rank, int prestige, BigInteger money) {
        UUID uuid = UUID.randomUUID();
        SeasonData initial = SeasonData.initial(1);
        SeasonData season = new SeasonData(1, rank, prestige, money, BigInteger.valueOf(77),
            initial.permanentMultiplier(), Map.of("OLYMPIAN", BigInteger.TWO), initial.pickaxe(),
            BigInteger.valueOf(1234), BigInteger.TEN, 2, true);
        return new PlayerProfile(new AccountData(uuid, "Tester", VipTier.NONE, null, Set.of(),
            PlayerSettings.defaults()), season);
    }
}
