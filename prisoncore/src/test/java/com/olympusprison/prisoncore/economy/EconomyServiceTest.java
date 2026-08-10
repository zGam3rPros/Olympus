package com.olympusprison.prisoncore.economy;

import com.olympusprison.prisoncore.player.AccountData;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerSettings;
import com.olympusprison.prisoncore.player.SeasonData;
import com.olympusprison.prisoncore.player.VipTier;
import org.junit.jupiter.api.Test;
import java.math.BigInteger;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EconomyServiceTest {
    private final EconomyService money = new EconomyService();
    private final TokenService tokens = new TokenService();

    @Test
    void depositsAndWithdrawalsUseExactBigIntegers() {
        PlayerProfile profile = profile();
        BigInteger huge = BigInteger.TEN.pow(60);
        assertEquals(BalanceChange.Status.SUCCESS, money.deposit(profile, huge).status());
        assertEquals(huge, profile.seasonData().money());
        assertEquals(BalanceChange.Status.SUCCESS, money.withdraw(profile, BigInteger.ONE).status());
        assertEquals(huge.subtract(BigInteger.ONE), profile.seasonData().money());
    }

    @Test
    void rejectsInvalidAndOverdrawnChangesWithoutMutation() {
        PlayerProfile profile = profile();
        assertEquals(BalanceChange.Status.INVALID_AMOUNT, money.deposit(profile, BigInteger.ZERO).status());
        assertEquals(BalanceChange.Status.INSUFFICIENT_FUNDS, money.withdraw(profile, BigInteger.ONE).status());
        assertEquals(BigInteger.ZERO, profile.seasonData().money());
    }

    @Test
    void tokenBalanceIsIndependentFromMoney() {
        PlayerProfile profile = profile();
        tokens.deposit(profile, BigInteger.valueOf(250));
        assertEquals(BigInteger.valueOf(250), profile.seasonData().tokens());
        assertEquals(BigInteger.ZERO, profile.seasonData().money());
    }

    private PlayerProfile profile() {
        UUID uuid = UUID.randomUUID();
        return new PlayerProfile(new AccountData(uuid, "Tester", VipTier.NONE, null, Set.of(),
            PlayerSettings.defaults()), SeasonData.initial(1));
    }
}
