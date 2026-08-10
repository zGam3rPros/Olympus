package com.olympusprison.prisoncore.pickaxe.prestige;

import com.olympusprison.prisoncore.player.PickaxeData;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;

public final class PickaxePrestigeService {
    public static final int MAXIMUM_PRESTIGE = 10;

    public Status prestige(PlayerProfile profile) {
        synchronized (profile) {
            SeasonData season = profile.seasonData();
            PickaxeData old = season.pickaxe();
            if (old.prestige() >= MAXIMUM_PRESTIGE) return Status.MAXIMUM;
            if (old.level() < 1000) return Status.LEVEL_REQUIRED;
            PickaxeData updated = new PickaxeData(1, java.math.BigInteger.ZERO, old.prestige() + 1,
                Math.min(10, old.unspentPrestigePoints() + 1), old.enchants(), old.perks(),
                old.selectedDestructiveEnchant(), old.blocksMined(), old.freeRespecAvailable()
                    || old.prestige() + 1 == MAXIMUM_PRESTIGE);
            profile.replaceSeasonData(replacePickaxe(season, updated), ProfileSection.PICKAXE,
                ProfileSection.PROGRESSION);
            return Status.SUCCESS;
        }
    }

    static SeasonData replacePickaxe(SeasonData season, PickaxeData pickaxe) {
        return new SeasonData(season.seasonId(), season.rank(), season.playerPrestige(), season.money(),
            season.tokens(), season.permanentMultiplier(), season.keys(), pickaxe, season.blocksMined(),
            season.keysFound(), season.tutorialStep(), season.tutorialCompleted());
    }

    public enum Status { SUCCESS, LEVEL_REQUIRED, MAXIMUM }
}
