package com.olympusprison.prisoncore.progression.rank;

import com.olympusprison.prisoncore.economy.BalanceChange;
import com.olympusprison.prisoncore.economy.EconomyService;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigInteger;

public final class RankService {
    private final RankCatalog catalog;
    private final EconomyService economy;

    public RankService(RankCatalog catalog, EconomyService economy) {
        this.catalog = catalog;
        this.economy = economy;
    }

    public RankDefinition current(PlayerProfile profile) {
        return catalog.definition(profile.seasonData().rank());
    }

    public RankUpResult rankUp(PlayerProfile profile) {
        return advance(profile, false);
    }

    public RankUpResult rankUpMax(PlayerProfile profile) {
        return advance(profile, true);
    }

    private RankUpResult advance(PlayerProfile profile, boolean maximum) {
        synchronized (profile) {
            SeasonData original = profile.seasonData();
            char rank = original.rank();
            if (rank == 'Z') {
                return new RankUpResult(RankUpResult.Status.ALREADY_MAX_RANK, rank, rank,
                    BigInteger.ZERO, original.money(), 0);
            }

            BigInteger available = original.money();
            BigInteger spent = BigInteger.ZERO;
            int advanced = 0;
            while (rank < 'Z') {
                BigInteger cost = catalog.definition(rank).costToNext();
                if (available.compareTo(cost) < 0) break;
                available = available.subtract(cost);
                spent = spent.add(cost);
                rank++;
                advanced++;
                if (!maximum) break;
            }
            if (advanced == 0) {
                return new RankUpResult(RankUpResult.Status.INSUFFICIENT_FUNDS, original.rank(),
                    original.rank(), BigInteger.ZERO, original.money(), 0);
            }

            BalanceChange withdrawal = economy.withdraw(profile, spent);
            if (!withdrawal.successful()) {
                throw new IllegalStateException("Rank funds changed during locked purchase");
            }

            SeasonData afterPayment = profile.seasonData();
            SeasonData updated = new SeasonData(afterPayment.seasonId(), rank, afterPayment.playerPrestige(),
                afterPayment.money(), afterPayment.tokens(), afterPayment.permanentMultiplier(), afterPayment.keys(),
                afterPayment.pickaxe(), afterPayment.blocksMined(), afterPayment.keysFound(),
                afterPayment.tutorialStep(), afterPayment.tutorialCompleted());
            profile.replaceSeasonData(updated, ProfileSection.PROGRESSION);
            return new RankUpResult(RankUpResult.Status.SUCCESS, original.rank(), rank, spent,
                afterPayment.money(), advanced);
        }
    }
}
