package com.olympusprison.prisoncore.pickaxe.prestige;

import com.olympusprison.prisoncore.player.PickaxeData;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class PrestigePerkService {
    public static final Set<String> KEYS = Set.of("TOKEN_MASTERY", "KEY_HUNTER", "OVERCLOCK", "LUCK", "DEVASTATION");

    public Status upgrade(PlayerProfile profile, String key) {
        synchronized (profile) {
            if (!KEYS.contains(key)) return Status.INVALID;
            var season = profile.seasonData();
            PickaxeData old = season.pickaxe();
            int level = old.perks().getOrDefault(key, 0);
            if (level >= 5) return Status.MAXIMUM;
            if (old.unspentPrestigePoints() <= 0) return Status.NO_POINTS;
            if (key.equals("DEVASTATION") && (old.prestige() < 4
                    || old.enchants().getOrDefault("EXCAVATION", 0) < 4)) return Status.LOCKED;
            Map<String, Integer> perks = new HashMap<>(old.perks());
            perks.put(key, level + 1);
            PickaxeData updated = new PickaxeData(old.level(), old.xp(), old.prestige(),
                old.unspentPrestigePoints() - 1, old.enchants(), perks, old.selectedDestructiveEnchant(),
                old.blocksMined(), old.freeRespecAvailable());
            profile.replaceSeasonData(PickaxePrestigeService.replacePickaxe(season, updated), ProfileSection.PICKAXE);
            return Status.SUCCESS;
        }
    }

    public Status respec(PlayerProfile profile) {
        synchronized (profile) {
            var season = profile.seasonData();
            PickaxeData old = season.pickaxe();
            int spent = old.perks().values().stream().mapToInt(Integer::intValue).sum();
            if (spent == 0) return Status.NOTHING_TO_RESET;
            if (!old.freeRespecAvailable()) return Status.RESPEC_TOKEN_REQUIRED;
            PickaxeData updated = new PickaxeData(old.level(), old.xp(), old.prestige(),
                Math.min(10, old.unspentPrestigePoints() + spent), old.enchants(), Map.of(),
                old.selectedDestructiveEnchant(), old.blocksMined(), false);
            profile.replaceSeasonData(PickaxePrestigeService.replacePickaxe(season, updated), ProfileSection.PICKAXE);
            return Status.SUCCESS;
        }
    }

    public enum Status { SUCCESS, INVALID, MAXIMUM, NO_POINTS, LOCKED, NOTHING_TO_RESET, RESPEC_TOKEN_REQUIRED }
}
