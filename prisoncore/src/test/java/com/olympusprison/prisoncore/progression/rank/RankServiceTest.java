package com.olympusprison.prisoncore.progression.rank;

import com.olympusprison.prisoncore.player.AccountData;
import com.olympusprison.prisoncore.economy.EconomyService;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerSettings;
import com.olympusprison.prisoncore.player.SeasonData;
import com.olympusprison.prisoncore.player.VipTier;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RankServiceTest {
    private final RankCatalog catalog = new RankCatalog(
        new RankCostCalculator(BigInteger.valueOf(25_000), new BigDecimal("1.55")),
        new RankMultiplierCalculator(BigDecimal.ONE, new BigDecimal("14")));
    private final RankService service = new RankService(catalog, new EconomyService());

    @Test
    void rankUpChargesExactlyOnce() {
        PlayerProfile profile = profileWithMoney(BigInteger.valueOf(30_000));
        RankUpResult result = service.rankUp(profile);
        assertEquals(RankUpResult.Status.SUCCESS, result.status());
        assertEquals('B', profile.seasonData().rank());
        assertEquals(BigInteger.valueOf(5_000), profile.seasonData().money());
    }

    @Test
    void rankUpMaxStopsBeforeUnaffordableRank() {
        BigInteger firstTwo = catalog.definition('A').costToNext().add(catalog.definition('B').costToNext());
        PlayerProfile profile = profileWithMoney(firstTwo);
        RankUpResult result = service.rankUpMax(profile);
        assertEquals(2, result.ranksAdvanced());
        assertEquals('C', profile.seasonData().rank());
        assertEquals(BigInteger.ZERO, profile.seasonData().money());
    }

    @Test
    void insufficientFundsDoesNotMutateProfile() {
        PlayerProfile profile = profileWithMoney(BigInteger.valueOf(24_999));
        assertEquals(RankUpResult.Status.INSUFFICIENT_FUNDS, service.rankUp(profile).status());
        assertEquals('A', profile.seasonData().rank());
        assertEquals(BigInteger.valueOf(24_999), profile.seasonData().money());
    }

    private PlayerProfile profileWithMoney(BigInteger money) {
        UUID uuid = UUID.randomUUID();
        SeasonData initial = SeasonData.initial(1);
        SeasonData season = new SeasonData(1, 'A', 0, money, initial.tokens(), initial.permanentMultiplier(),
            initial.keys(), initial.pickaxe(), initial.blocksMined(), initial.keysFound(),
            initial.tutorialStep(), initial.tutorialCompleted());
        return new PlayerProfile(new AccountData(uuid, "Tester", VipTier.NONE, null, Set.of(),
            PlayerSettings.defaults()), season);
    }
}
