package com.olympusprison.prisoncore.pickaxe.enchant;

import com.olympusprison.prisoncore.economy.TokenService;
import com.olympusprison.prisoncore.player.PickaxeData;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.ProfileSection;
import com.olympusprison.prisoncore.player.SeasonData;
import java.math.BigInteger;
import java.util.HashMap;

public final class PickaxeEnchantService {
    private final TokenService tokens;

    public PickaxeEnchantService(TokenService tokens) { this.tokens = tokens; }

    public Purchase quote(PlayerProfile profile, PickaxeEnchantDefinition enchant, int requested) {
        int current = profile.seasonData().pickaxe().enchants().getOrDefault(enchant.key(), 0);
        int amount = Math.max(0, Math.min(requested, enchant.maximumLevel() - current));
        BigInteger cost = BigInteger.ZERO;
        for (int i = 0; i < amount; i++) cost = cost.add(enchant.costAt(current + i));
        return new Purchase(current, amount, cost, false);
    }

    public Purchase maximumAffordable(PlayerProfile profile, PickaxeEnchantDefinition enchant) {
        int current = profile.seasonData().pickaxe().enchants().getOrDefault(enchant.key(), 0);
        BigInteger balance = profile.seasonData().tokens();
        BigInteger cost = BigInteger.ZERO;
        int amount = 0;
        while (current + amount < enchant.maximumLevel()) {
            BigInteger next = enchant.costAt(current + amount);
            if (cost.add(next).compareTo(balance) > 0) break;
            cost = cost.add(next);
            amount++;
        }
        return new Purchase(current, amount, cost, false);
    }

    public Purchase buy(PlayerProfile profile, PickaxeEnchantDefinition enchant, int requested, boolean maximum) {
        synchronized (profile) {
            var pickaxe = profile.seasonData().pickaxe();
            if (!enchant.unlocked(pickaxe.prestige(), pickaxe.level()))
                return new Purchase(pickaxe.enchants().getOrDefault(enchant.key(), 0), 0, BigInteger.ZERO, false);
            Purchase purchase = maximum ? maximumAffordable(profile, enchant) : quote(profile, enchant, requested);
            if (purchase.amount() <= 0 || profile.seasonData().tokens().compareTo(purchase.cost()) < 0)
                return new Purchase(purchase.oldLevel(), 0, purchase.cost(), false);
            if (!tokens.withdraw(profile, purchase.cost()).successful())
                return new Purchase(purchase.oldLevel(), 0, purchase.cost(), false);
            SeasonData season = profile.seasonData();
            PickaxeData old = season.pickaxe();
            HashMap<String, Integer> levels = new HashMap<>(old.enchants());
            levels.put(enchant.key(), purchase.oldLevel() + purchase.amount());
            String selected = old.selectedDestructiveEnchant();
            if (selected == null && (enchant.key().equals("EXPLOSIVE") || enchant.key().equals("EXCAVATION")))
                selected = enchant.key();
            PickaxeData updated = new PickaxeData(old.level(), old.xp(), old.prestige(),
                old.unspentPrestigePoints(), levels, old.perks(), selected, old.blocksMined(),
                old.freeRespecAvailable());
            profile.replaceSeasonData(new SeasonData(season.seasonId(), season.rank(), season.playerPrestige(),
                season.money(), season.tokens(), season.permanentMultiplier(), season.keys(), updated,
                season.blocksMined(), season.keysFound(), season.tutorialStep(), season.tutorialCompleted()),
                ProfileSection.PICKAXE);
            return new Purchase(purchase.oldLevel(), purchase.amount(), purchase.cost(), true);
        }
    }

    public boolean selectDestructive(PlayerProfile profile, String key) {
        if (!key.equals("EXPLOSIVE") && !key.equals("EXCAVATION")) return false;
        synchronized (profile) {
            var season = profile.seasonData();
            PickaxeData old = season.pickaxe();
            if (old.enchants().getOrDefault(key, 0) <= 0) return false;
            PickaxeData updated = new PickaxeData(old.level(), old.xp(), old.prestige(),
                old.unspentPrestigePoints(), old.enchants(), old.perks(), key, old.blocksMined(),
                old.freeRespecAvailable());
            profile.replaceSeasonData(new SeasonData(season.seasonId(), season.rank(), season.playerPrestige(),
                season.money(), season.tokens(), season.permanentMultiplier(), season.keys(), updated,
                season.blocksMined(), season.keysFound(), season.tutorialStep(), season.tutorialCompleted()),
                ProfileSection.PICKAXE);
            return true;
        }
    }

    public record Purchase(int oldLevel, int amount, BigInteger cost, boolean successful) {}
}
