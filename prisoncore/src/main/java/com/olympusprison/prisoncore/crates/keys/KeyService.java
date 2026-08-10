package com.olympusprison.prisoncore.crates.keys;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.Map;

public final class KeyService {
    public void deposit(PlayerProfile profile, Map<String, BigInteger> additions, boolean naturallyFound) {
        if (additions == null || additions.isEmpty()) return;
        synchronized (profile) {
            SeasonData old = profile.seasonData();
            Map<String, BigInteger> keys = new HashMap<>(old.keys());
            BigInteger found = BigInteger.ZERO;
            for (var entry : additions.entrySet()) {
                if (entry.getValue() == null || entry.getValue().signum() <= 0) continue;
                keys.merge(entry.getKey(), entry.getValue(), BigInteger::add);
                found = found.add(entry.getValue());
            }
            profile.replaceSeasonData(new SeasonData(old.seasonId(), old.rank(), old.playerPrestige(), old.money(),
                old.tokens(), old.permanentMultiplier(), keys, old.pickaxe(), old.blocksMined(),
                naturallyFound ? old.keysFound().add(found) : old.keysFound(), old.tutorialStep(),
                old.tutorialCompleted()), ProfileSection.KEYS, ProfileSection.STATISTICS);
        }
    }
}
