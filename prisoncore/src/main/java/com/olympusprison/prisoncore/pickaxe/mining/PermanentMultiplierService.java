package com.olympusprison.prisoncore.pickaxe.mining;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigDecimal;

public final class PermanentMultiplierService {
    public void addBasisPoints(PlayerProfile profile, int basisPoints) {
        if (basisPoints <= 0) return;
        synchronized (profile) {
            SeasonData old = profile.seasonData();
            BigDecimal addition = BigDecimal.valueOf(basisPoints, 2); // 1 bp unit here is 0.01x.
            profile.replaceSeasonData(new SeasonData(old.seasonId(), old.rank(), old.playerPrestige(), old.money(),
                old.tokens(), old.permanentMultiplier().add(addition), old.keys(), old.pickaxe(), old.blocksMined(),
                old.keysFound(), old.tutorialStep(), old.tutorialCompleted()), ProfileSection.PROGRESSION);
        }
    }
}
