package com.olympusprison.prisoncore.pickaxe;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class PickaxeListener implements Listener {
    private final JavaPlugin plugin;
    private final PlayerService profiles;
    private final PickaxeItemService items;
    private final PickaxeMenuService menus;
    private BukkitTask guardian;

    public PickaxeListener(JavaPlugin plugin, PlayerService profiles, PickaxeItemService items,
                           PickaxeMenuService menus) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.items = items;
        this.menus = menus;
    }

    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        guardian = plugin.getServer().getScheduler().runTaskTimer(plugin, this::ensureAll, 20L, 20L);
    }

    public void stop() { if (guardian != null) guardian.cancel(); }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> ensure(event.getPlayer()), 3L);
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (!items.belongsTo(event.getItem(), event.getPlayer().getUniqueId())) return;
        PlayerProfile profile = profiles.findOnline(event.getPlayer().getUniqueId()).orElse(null);
        if (profile == null) return;
        event.setCancelled(true);
        menus.open(event.getPlayer(), profile);
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (!items.isBound(event.getItemDrop().getItemStack())) return;
        event.setCancelled(true);
        event.getPlayer().sendMessage(com.olympusprison.prisoncore.display.OlympusTheme.warning(
            "El Pico del Olimpo está ligado a tu cuenta y no puede tirarse."));
    }

    @EventHandler
    public void onPickup(EntityPickupItemEvent event) {
        if (items.isBound(event.getItem().getItemStack())) event.setCancelled(true);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        event.getDrops().removeIf(items::isBound);
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> ensure(event.getPlayer()), 2L);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        boolean bound = items.isBound(event.getCurrentItem()) || items.isBound(event.getCursor());
        if (!bound && event.getHotbarButton() >= 0) {
            bound = items.isBound(event.getWhoClicked().getInventory().getItem(event.getHotbarButton()));
        }
        if (!bound) return;
        boolean topSlot = event.getRawSlot() >= 0 && event.getRawSlot() < event.getView().getTopInventory().getSize();
        boolean shiftMove = event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY;
        if (topSlot || shiftMove || event.getView().getTopInventory().getType() != org.bukkit.event.inventory.InventoryType.CRAFTING) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!items.isBound(event.getOldCursor())) return;
        int topSize = event.getView().getTopInventory().getSize();
        if (event.getRawSlots().stream().anyMatch(slot -> slot < topSize)) event.setCancelled(true);
    }

    private void ensureAll() { Bukkit.getOnlinePlayers().forEach(this::ensure); }

    private void ensure(Player player) {
        profiles.findOnline(player.getUniqueId()).ifPresent(profile -> {
            items.ensure(player, profile);
            int efficiency = profile.seasonData().pickaxe().enchants().getOrDefault("EFFICIENCY", 0);
            if (efficiency > 0 && items.belongsTo(player.getInventory().getItemInMainHand(), player.getUniqueId())
                    && player.getWorld().getName().equals(com.olympusprison.prisoncore.mine.MineWorldService.WORLD_NAME)) {
                int amplifier = Math.min(4, Math.max(0, (efficiency - 1) / 20));
                player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.HASTE,
                    30, amplifier, true, false, false));
            }
        });
    }
}
