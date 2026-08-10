package com.olympusprison.prisoncore.economy;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigInteger;

public final class EconomyService {
    public BalanceChange deposit(PlayerProfile profile, BigInteger amount) {
        return change(profile, amount);
    }

    public BalanceChange withdraw(PlayerProfile profile, BigInteger amount) {
        if (amount == null || amount.signum() <= 0) return invalid(profile);
        return change(profile, amount.negate());
    }

    private BalanceChange change(PlayerProfile profile, BigInteger delta) {
        synchronized (profile) {
            BigInteger before = profile.seasonData().money();
            if (delta == null || delta.signum() == 0) return invalid(profile);
            BigInteger after = before.add(delta);
            if (after.signum() < 0) {
                return new BalanceChange(BalanceChange.Status.INSUFFICIENT_FUNDS,
                    BalanceChange.Resource.MONEY, before, delta, before);
            }
            replaceMoney(profile, after);
            return new BalanceChange(BalanceChange.Status.SUCCESS, BalanceChange.Resource.MONEY,
                before, delta, after);
        }
    }

    private BalanceChange invalid(PlayerProfile profile) {
        BigInteger balance = profile.seasonData().money();
        return new BalanceChange(BalanceChange.Status.INVALID_AMOUNT, BalanceChange.Resource.MONEY,
            balance, BigInteger.ZERO, balance);
    }

    private void replaceMoney(PlayerProfile profile, BigInteger money) {
        SeasonData old = profile.seasonData();
        profile.replaceSeasonData(new SeasonData(old.seasonId(), old.rank(), old.playerPrestige(), money,
            old.tokens(), old.permanentMultiplier(), old.keys(), old.pickaxe(), old.blocksMined(),
            old.keysFound(), old.tutorialStep(), old.tutorialCompleted()), ProfileSection.ECONOMY);
    }
}
