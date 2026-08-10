package com.olympusprison.prisoncore.economy;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigInteger;

public final class TokenService {
    public BalanceChange deposit(PlayerProfile profile, BigInteger amount) {
        return change(profile, amount);
    }

    public BalanceChange withdraw(PlayerProfile profile, BigInteger amount) {
        if (amount == null || amount.signum() <= 0) return invalid(profile);
        return change(profile, amount.negate());
    }

    private BalanceChange change(PlayerProfile profile, BigInteger delta) {
        synchronized (profile) {
            BigInteger before = profile.seasonData().tokens();
            if (delta == null || delta.signum() == 0) return invalid(profile);
            BigInteger after = before.add(delta);
            if (after.signum() < 0) {
                return new BalanceChange(BalanceChange.Status.INSUFFICIENT_FUNDS,
                    BalanceChange.Resource.TOKENS, before, delta, before);
            }
            SeasonData old = profile.seasonData();
            profile.replaceSeasonData(new SeasonData(old.seasonId(), old.rank(), old.playerPrestige(), old.money(),
                after, old.permanentMultiplier(), old.keys(), old.pickaxe(), old.blocksMined(),
                old.keysFound(), old.tutorialStep(), old.tutorialCompleted()), ProfileSection.ECONOMY);
            return new BalanceChange(BalanceChange.Status.SUCCESS, BalanceChange.Resource.TOKENS,
                before, delta, after);
        }
    }

    private BalanceChange invalid(PlayerProfile profile) {
        BigInteger balance = profile.seasonData().tokens();
        return new BalanceChange(BalanceChange.Status.INVALID_AMOUNT, BalanceChange.Resource.TOKENS,
            balance, BigInteger.ZERO, balance);
    }
}
