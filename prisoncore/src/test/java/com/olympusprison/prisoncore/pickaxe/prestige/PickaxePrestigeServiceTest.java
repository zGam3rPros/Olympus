package com.olympusprison.prisoncore.pickaxe.prestige;

import com.olympusprison.prisoncore.player.AccountData;
import com.olympusprison.prisoncore.player.PickaxeData;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerSettings;
import com.olympusprison.prisoncore.player.SeasonData;
import com.olympusprison.prisoncore.player.VipTier;
import java.math.BigInteger;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PickaxePrestigeServiceTest {
    @Test
    void prestigeResetsLevelAndXpButPreservesEnchantsAndTokens() {
        PickaxeData pickaxe = new PickaxeData(1000, BigInteger.valueOf(999), 0, 0,
            Map.of("FORTUNE", 25), Map.of(), "EXPLOSIVE", BigInteger.valueOf(500), false);
        PlayerProfile profile = profile(pickaxe, BigInteger.valueOf(1234));
        assertEquals(PickaxePrestigeService.Status.SUCCESS, new PickaxePrestigeService().prestige(profile));
        assertEquals(1, profile.seasonData().pickaxe().level());
        assertEquals(BigInteger.ZERO, profile.seasonData().pickaxe().xp());
        assertEquals(1, profile.seasonData().pickaxe().prestige());
        assertEquals(1, profile.seasonData().pickaxe().unspentPrestigePoints());
        assertEquals(25, profile.seasonData().pickaxe().enchants().get("FORTUNE"));
        assertEquals(BigInteger.valueOf(1234), profile.seasonData().tokens());
    }

    @Test
    void reachingP10GrantsSingleFreeRespec() {
        PlayerProfile profile = profile(new PickaxeData(1000, BigInteger.ZERO, 9, 0,
            Map.of("EXCAVATION", 4), Map.of("LUCK", 2), "EXCAVATION", BigInteger.ZERO, false), BigInteger.ZERO);
        new PickaxePrestigeService().prestige(profile);
        assertTrue(profile.seasonData().pickaxe().freeRespecAvailable());
        PrestigePerkService perks = new PrestigePerkService();
        assertEquals(PrestigePerkService.Status.SUCCESS, perks.respec(profile));
        assertFalse(profile.seasonData().pickaxe().freeRespecAvailable());
        assertEquals(3, profile.seasonData().pickaxe().unspentPrestigePoints());
    }

    private PlayerProfile profile(PickaxeData pickaxe, BigInteger tokens) {
        UUID uuid = UUID.randomUUID();
        SeasonData initial = SeasonData.initial(1);
        SeasonData season = new SeasonData(1, 'A', 0, BigInteger.ZERO, tokens,
            initial.permanentMultiplier(), Map.of(), pickaxe, BigInteger.ZERO, BigInteger.ZERO, 0, false);
        return new PlayerProfile(new AccountData(uuid, "Miner", VipTier.NONE, null, Set.of(),
            PlayerSettings.defaults()), season);
    }
}
