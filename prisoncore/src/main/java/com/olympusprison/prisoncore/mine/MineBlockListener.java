package com.olympusprison.prisoncore.mine;

import com.olympusprison.prisoncore.mining.MiningContext;
import com.olympusprison.prisoncore.mining.MiningEngine;
import com.olympusprison.prisoncore.mining.MiningResult;
import com.olympusprison.prisoncore.mining.MiningRewardProcessor;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import com.olympusprison.prisoncore.progression.playerprestige.PlayerPrestigeMultiplierCalculator;
import com.olympusprison.prisoncore.progression.rank.RankCatalog;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.plugin.java.JavaPlugin;
import java.math.BigDecimal;
import com.olympusprison.prisoncore.vip.VipService;
import com.olympusprison.prisoncore.pickaxe.PickaxeItemService;
import com.olympusprison.prisoncore.pickaxe.mining.PickaxeWorldEffectService;
import com.olympusprison.prisoncore.pickaxe.mining.PickaxeProcStateService;
import com.olympusprison.prisoncore.display.NumberFormatter;
import com.olympusprison.prisoncore.display.OlympusTheme;
import net.kyori.adventure.text.format.TextDecoration;

public final class MineBlockListener implements Listener {
    private final JavaPlugin plugin;
    private final PlayerService profiles;
    private final MineService mines;
    private final MineGenerationService generation;
    private final MiningEngine engine;
    private final MiningRewardProcessor rewards;
    private final RankCatalog ranks;
    private final PlayerPrestigeMultiplierCalculator prestigeMultipliers;
    private final VipService vip;
    private final PickaxeItemService pickaxeItems;
    private final PickaxeWorldEffectService worldEffects;
    private final PickaxeProcStateService procStates;

    public MineBlockListener(JavaPlugin plugin, PlayerService profiles, MineService mines,
                             MineGenerationService generation, MiningEngine engine,
                             MiningRewardProcessor rewards, RankCatalog ranks,
                             PlayerPrestigeMultiplierCalculator prestigeMultipliers, VipService vip,
                             PickaxeItemService pickaxeItems, PickaxeWorldEffectService worldEffects,
                             PickaxeProcStateService procStates) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.mines = mines;
        this.generation = generation;
        this.engine = engine;
        this.rewards = rewards;
        this.ranks = ranks;
        this.prestigeMultipliers = prestigeMultipliers;
        this.vip = vip;
        this.pickaxeItems = pickaxeItems;
        this.worldEffects = worldEffects;
        this.procStates = procStates;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!MineWorldService.WORLD_NAME.equals(event.getBlock().getWorld().getName())) return;
        PlayerProfile profile = profiles.findOnline(event.getPlayer().getUniqueId()).orElse(null);
        MineRegion mine = mines.findCached(event.getPlayer().getUniqueId()).orElse(null);
        Block block = event.getBlock();
        if (profile == null || mine == null || !mines.isValidMiningBlock(mine, block.getWorld().getName(),
                block.getX(), block.getY(), block.getZ())) {
            event.setCancelled(true);
            return;
        }
        if (!pickaxeItems.belongsTo(event.getPlayer().getInventory().getItemInMainHand(), profile.uuid())) {
            event.setCancelled(true);
            event.getPlayer().sendMessage(com.olympusprison.prisoncore.display.OlympusTheme.warning(
                "Debes usar tu Pico del Olimpo para minar aquí."));
            return;
        }
        if (block.getType() == Material.AIR) {
            event.setCancelled(true);
            return;
        }

        event.setCancelled(true);
        event.setDropItems(false);
        event.setExpToDrop(0);
        block.setType(Material.AIR, false);

        var activated = worldEffects.activate(event.getPlayer(), block, mine, profile.seasonData().pickaxe());
        activated.blocks().forEach(extra -> extra.setType(Material.AIR, false));
        int destroyed = 1 + activated.blocks().size();

        var season = profile.seasonData();
        MiningContext context = new MiningContext(profile.uuid(), destroyed, BigDecimal.ONE,
            ranks.definition(season.rank()).saleMultiplier(),
            prestigeMultipliers.multiplier(season.playerPrestige()), season.permanentMultiplier(),
            BigDecimal.ONE, BigDecimal.ONE, season.pickaxe().enchants(), season.pickaxe().perks());
        var vipTier = vip.activeTier(profile.accountData(), event.getPlayer()::hasPermission);
        MiningResult calculated = engine.calculate(context);
        if (destroyed > 1) {
            int weightedBlocks = 1 + (int) Math.floor(activated.blocks().size() * activated.xpFactor());
            calculated = new MiningResult(calculated.blocksDestroyed(), calculated.money(), calculated.tokens(),
                calculated.pickaxeXp().multiply(java.math.BigInteger.valueOf(weightedBlocks))
                    .divide(java.math.BigInteger.valueOf(destroyed)), calculated.keys(), calculated.specialRewards());
        }
        calculated = procStates.apply(profile.uuid(), season.pickaxe(), calculated);
        MiningResult result = vip.applyMiningBenefits(vipTier, calculated);
        int levelBefore = profile.seasonData().pickaxe().level();
        rewards.process(profile, result);
        showMiningResult(event.getPlayer(), destroyed, activated.name(), result);
        notifyProcs(event.getPlayer(), result);
        int levelAfter = profile.seasonData().pickaxe().level();
        if (levelAfter > levelBefore) event.getPlayer().sendMessage(
            com.olympusprison.prisoncore.display.OlympusTheme.success(
                "Tu Pico del Olimpo alcanzó el nivel " + levelAfter + "."));

        MineService.MineConsumption consumption = mines.consumeBlocks(profile.uuid(), destroyed);
        if (consumption != null && consumption.resetRequired()) {
            event.getPlayer().sendMessage(com.olympusprison.prisoncore.display.OlympusTheme.warning(
                "Tu mina llegó al 15%; estamos reconstruyendo los bloques."));
            mines.persist(consumption.region()).thenCompose(ignored -> generation.prepare(consumption.region()))
                .exceptionally(error -> {
                    plugin.getLogger().log(java.util.logging.Level.SEVERE,
                        "Automatic mine reset failed for " + profile.uuid(), error);
                    return null;
                });
        }
    }

    private void showMiningResult(org.bukkit.entity.Player player, int destroyed, String effect,
                                  MiningResult result) {
        Component message = Component.text("✦ ", OlympusTheme.GOLD, TextDecoration.BOLD)
            .append(Component.text(destroyed + " bloque" + (destroyed == 1 ? "" : "s"), OlympusTheme.IVORY))
            .append(Component.text("  •  +", NamedTextColor.DARK_GRAY))
            .append(Component.text(NumberFormatter.compact(result.tokens()) + " tokens",
                OlympusTheme.GOLD, TextDecoration.BOLD))
            .append(Component.text("  •  +$", NamedTextColor.DARK_GRAY))
            .append(Component.text(NumberFormatter.compact(result.money()), OlympusTheme.SUCCESS,
                TextDecoration.BOLD));
        if (!effect.isBlank()) message = message.append(Component.text("  •  ", NamedTextColor.DARK_GRAY))
            .append(Component.text(effect, OlympusTheme.PURPLE, TextDecoration.BOLD));
        player.sendActionBar(message.decoration(TextDecoration.ITALIC, false));
    }

    private void notifyProcs(org.bukkit.entity.Player player, MiningResult result) {
        var special = result.specialRewards();
        if (special.containsKey("START_TOKEN_STORM")) {
            player.sendMessage(com.olympusprison.prisoncore.display.OlympusTheme.success(
                "⚡ ¡TORMENTA DE TOKENS! Durante " + special.get("START_TOKEN_STORM") + " segundos."));
            player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .45F, 1.5F);
        }
        if (special.containsKey("START_KEY_STORM")) {
            player.sendMessage(com.olympusprison.prisoncore.display.OlympusTheme.success(
                "✦ ¡TORMENTA DE LLAVES! Durante " + special.get("START_KEY_STORM") + " segundos."));
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, .65F, 1.2F);
        }
        if (special.containsKey("JACKPOT")) {
            player.sendMessage(com.olympusprison.prisoncore.display.OlympusTheme.success(
                "✦✦✦ ¡JACKPOT DEL OLIMPO! Recompensas extraordinarias acreditadas."));
            player.playSound(player.getLocation(), org.bukkit.Sound.UI_TOAST_CHALLENGE_COMPLETE, 1F, .8F);
        }
        if (special.containsKey("PERMANENT_MULTIPLIER_BPS")) player.sendMessage(
            com.olympusprison.prisoncore.display.OlympusTheme.success("Multiplicador permanente +0.0"
                + special.get("PERMANENT_MULTIPLIER_BPS") + "x."));
        if (special.containsKey("LUCKY_BLOCK")) player.sendMessage(
            com.olympusprison.prisoncore.display.OlympusTheme.success("★ Encontraste un Bloque de la Suerte."));
    }
}
