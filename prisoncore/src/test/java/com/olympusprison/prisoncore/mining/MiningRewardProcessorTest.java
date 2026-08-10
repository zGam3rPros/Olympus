package com.olympusprison.prisoncore.mining;

import com.olympusprison.prisoncore.economy.EconomyService;
import com.olympusprison.prisoncore.economy.TokenService;
import com.olympusprison.prisoncore.pickaxe.level.PickaxeExperienceService;
import com.olympusprison.prisoncore.player.AccountData;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerSettings;
import com.olympusprison.prisoncore.player.SeasonData;
import com.olympusprison.prisoncore.player.VipTier;
import org.junit.jupiter.api.Test;
import java.math.BigInteger;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MiningRewardProcessorTest {
    @Test
    void distributesResultThroughDomainServices() {
        UUID uuid = UUID.randomUUID();
        PlayerProfile profile = new PlayerProfile(new AccountData(uuid, "Miner", VipTier.NONE, null,
            Set.of(), PlayerSettings.defaults()), SeasonData.initial(1));
        MiningRewardProcessor processor = new MiningRewardProcessor(new EconomyService(), new TokenService(),
            new PickaxeExperienceService(1000, 50, 1.5, 0.0062),
            new com.olympusprison.prisoncore.crates.keys.KeyService());

        processor.process(profile, new MiningResult(100, BigInteger.valueOf(50_000),
            BigInteger.valueOf(12), BigInteger.valueOf(100), Map.of(), Map.of()));

        assertEquals(BigInteger.valueOf(50_000), profile.seasonData().money());
        assertEquals(BigInteger.valueOf(12), profile.seasonData().tokens());
        assertEquals(BigInteger.valueOf(100), profile.seasonData().blocksMined());
        assertEquals(2, profile.seasonData().pickaxe().level());
        assertEquals(BigInteger.valueOf(48), profile.seasonData().pickaxe().xp());
    }
}
