package com.olympusprison.prisoncore.mining;

import com.olympusprison.prisoncore.economy.EconomyService;
import com.olympusprison.prisoncore.economy.TokenService;
import com.olympusprison.prisoncore.pickaxe.level.PickaxeExperienceService;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigInteger;
import com.olympusprison.prisoncore.crates.keys.KeyService;
import com.olympusprison.prisoncore.pickaxe.mining.PermanentMultiplierService;

public final class MiningRewardProcessor {
    private final EconomyService economy;
    private final TokenService tokens;
    private final PickaxeExperienceService pickaxeExperience;
    private final KeyService keys;
    private final PermanentMultiplierService multipliers;

    public MiningRewardProcessor(EconomyService economy, TokenService tokens,
                                 PickaxeExperienceService pickaxeExperience, KeyService keys) {
        this(economy, tokens, pickaxeExperience, keys, new PermanentMultiplierService());
    }

    public MiningRewardProcessor(EconomyService economy, TokenService tokens,
                                 PickaxeExperienceService pickaxeExperience, KeyService keys,
                                 PermanentMultiplierService multipliers) {
        this.economy = economy;
        this.tokens = tokens;
        this.pickaxeExperience = pickaxeExperience;
        this.keys = keys;
        this.multipliers = multipliers;
    }

    public void process(PlayerProfile profile, MiningResult result) {
        synchronized (profile) {
            if (result.money().signum() > 0) economy.deposit(profile, result.money());
            if (result.tokens().signum() > 0) tokens.deposit(profile, result.tokens());
            if (result.pickaxeXp().signum() > 0) pickaxeExperience.add(profile, result.pickaxeXp());
            if (!result.keys().isEmpty()) keys.deposit(profile, result.keys(), true);
            BigInteger multiplierBps = result.specialRewards().get("PERMANENT_MULTIPLIER_BPS");
            if (multiplierBps != null) multipliers.addBasisPoints(profile, multiplierBps.intValue());

            SeasonData current = profile.seasonData();
            var oldPickaxe = current.pickaxe();
            var updatedPickaxe = new com.olympusprison.prisoncore.player.PickaxeData(oldPickaxe.level(),
                oldPickaxe.xp(), oldPickaxe.prestige(), oldPickaxe.unspentPrestigePoints(),
                oldPickaxe.enchants(), oldPickaxe.perks(), oldPickaxe.selectedDestructiveEnchant(),
                oldPickaxe.blocksMined().add(BigInteger.valueOf(result.blocksDestroyed())),
                oldPickaxe.freeRespecAvailable());
            profile.replaceSeasonData(new SeasonData(current.seasonId(), current.rank(), current.playerPrestige(),
                current.money(), current.tokens(), current.permanentMultiplier(), current.keys(), updatedPickaxe,
                current.blocksMined().add(BigInteger.valueOf(result.blocksDestroyed())), current.keysFound(),
                current.tutorialStep(), current.tutorialCompleted()), ProfileSection.STATISTICS, ProfileSection.PICKAXE);
        }
    }
}
