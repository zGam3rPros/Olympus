package com.olympusprison.prisoncore.progression.playerprestige;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigInteger;

public final class PlayerPrestigeService {
    private final int maximumPrestige;
    private final PlayerPrestigeCostCalculator costs;
    private final PlayerPrestigeMultiplierCalculator multipliers;

    public PlayerPrestigeService(int maximumPrestige, PlayerPrestigeCostCalculator costs,
                                 PlayerPrestigeMultiplierCalculator multipliers) {
        this.maximumPrestige = maximumPrestige;
        this.costs = costs;
        this.multipliers = multipliers;
    }

    public BigInteger costForNext(PlayerProfile profile) {
        return costs.costForNext(profile.seasonData().playerPrestige());
    }

    public int maximumPrestige() { return maximumPrestige; }

    public PlayerPrestigeResult prestige(PlayerProfile profile) {
        synchronized (profile) {
            SeasonData old = profile.seasonData();
            int current = old.playerPrestige();
            BigInteger cost = current >= maximumPrestige ? BigInteger.ZERO : costs.costForNext(current);
            if (current >= maximumPrestige) return result(PlayerPrestigeResult.Status.MAX_PRESTIGE, old, cost);
            if (old.rank() != 'Z') return result(PlayerPrestigeResult.Status.RANK_Z_REQUIRED, old, cost);
            if (old.money().compareTo(cost) < 0) return result(PlayerPrestigeResult.Status.INSUFFICIENT_FUNDS, old, cost);

            int next = current + 1;
            SeasonData updated = new SeasonData(old.seasonId(), 'A', next, BigInteger.ZERO,
                old.tokens(), old.permanentMultiplier(), old.keys(), old.pickaxe(), old.blocksMined(),
                old.keysFound(), old.tutorialStep(), old.tutorialCompleted());
            profile.replaceSeasonData(updated, ProfileSection.PROGRESSION, ProfileSection.ECONOMY);
            return new PlayerPrestigeResult(PlayerPrestigeResult.Status.SUCCESS, current, next, cost,
                old.money(), multipliers.multiplier(next));
        }
    }

    private PlayerPrestigeResult result(PlayerPrestigeResult.Status status, SeasonData data, BigInteger cost) {
        return new PlayerPrestigeResult(status, data.playerPrestige(), data.playerPrestige(), cost,
            BigInteger.ZERO, multipliers.multiplier(data.playerPrestige()));
    }
}
