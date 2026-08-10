package com.olympusprison.prisoncore.pickaxe.level;

import com.olympusprison.prisoncore.player.PickaxeData;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigInteger;

public final class PickaxeExperienceService {
    private final int maxLevel;
    private final double base;
    private final double linear;
    private final double quadratic;

    public PickaxeExperienceService(int maxLevel, double base, double linear, double quadratic) {
        this.maxLevel = maxLevel;
        this.base = base;
        this.linear = linear;
        this.quadratic = quadratic;
    }

    public int add(PlayerProfile profile, BigInteger amount) {
        if (amount == null || amount.signum() <= 0) return 0;
        synchronized (profile) {
            SeasonData season = profile.seasonData();
            PickaxeData old = season.pickaxe();
            int level = old.level();
            BigInteger xp = old.xp().add(amount);
            int levelsGained = 0;
            while (level < maxLevel) {
                BigInteger required = requiredForNext(level);
                if (xp.compareTo(required) < 0) break;
                xp = xp.subtract(required);
                level++;
                levelsGained++;
            }
            PickaxeData updatedPickaxe = new PickaxeData(level, xp, old.prestige(),
                old.unspentPrestigePoints(), old.enchants(), old.perks(), old.selectedDestructiveEnchant(),
                old.blocksMined(), old.freeRespecAvailable());
            profile.replaceSeasonData(new SeasonData(season.seasonId(), season.rank(), season.playerPrestige(),
                season.money(), season.tokens(), season.permanentMultiplier(), season.keys(), updatedPickaxe,
                season.blocksMined(), season.keysFound(), season.tutorialStep(), season.tutorialCompleted()),
                ProfileSection.PICKAXE);
            return levelsGained;
        }
    }

    public BigInteger requiredForNext(int currentLevel) {
        if (currentLevel < 1 || currentLevel > maxLevel) throw new IllegalArgumentException("Invalid pickaxe level");
        return BigInteger.valueOf((long) Math.ceil(base + linear * currentLevel + quadratic * currentLevel * currentLevel));
    }
}
