package com.olympusprison.prisoncore.display;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import com.olympusprison.prisoncore.player.VipTier;
import com.olympusprison.prisoncore.vip.VipService;
import java.util.Comparator;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class OlympusTabService implements Listener {
    private final JavaPlugin plugin;
    private final PlayerService profiles;
    private final VipService vip;
    private BukkitTask updateTask;

    public OlympusTabService(JavaPlugin plugin, PlayerService profiles, VipService vip) {
        this.plugin = plugin;
        this.profiles = profiles;
        this.vip = vip;
    }

    public void start() {
        plugin.getServer().getPluginManager().registerEvents(this, plugin);
        updateTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::updateAll, 20L, 20L);
    }

    public void stop() {
        if (updateTask != null) updateTask.cancel();
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playerListName(null);
            player.sendPlayerListHeaderAndFooter(Component.empty(), Component.empty());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> updateAll(), 2L);
    }

    private void updateAll() {
        for (Player listed : Bukkit.getOnlinePlayers()) updateName(listed);
        for (Player viewer : Bukkit.getOnlinePlayers()) updateHeaderAndFooter(viewer);
    }

    private void updateName(Player player) {
        PlayerProfile profile = profiles.findOnline(player.getUniqueId()).orElse(null);
        if (profile == null) return;
        Identity identity = identity(player, profile);
        player.playerListName(tag(identity.label(), identity.color())
            .append(Component.space())
            .append(Component.text(player.getName(), OlympusTheme.IVORY, TextDecoration.BOLD)));
        player.setPlayerListOrder(identity.order());
    }

    private void updateHeaderAndFooter(Player viewer) {
        PlayerProfile profile = profiles.findOnline(viewer.getUniqueId()).orElse(null);
        if (profile == null) return;
        Component header = Component.newline()
            .append(Component.text("✦  ", OlympusTheme.MARBLE))
            .append(Component.text("OLYMPUS PRISON", OlympusTheme.GOLD, TextDecoration.BOLD))
            .append(Component.text("  ✦", OlympusTheme.MARBLE))
            .append(Component.newline())
            .append(Component.text("╭  Bienvenido al Olimpo, ", OlympusTheme.MUTED))
            .append(Component.text(viewer.getName(), OlympusTheme.IVORY, TextDecoration.BOLD))
            .append(Component.text("  ╮", OlympusTheme.MUTED))
            .append(Component.newline())
            .append(Component.text("Tu leyenda continúa  •  Rango ", OlympusTheme.MUTED))
            .append(Component.text(String.valueOf(profile.seasonData().rank()), OlympusTheme.MARBLE,
                TextDecoration.BOLD))
            .append(Component.text("  •  Prestigio ", OlympusTheme.MUTED))
            .append(Component.text(String.valueOf(profile.seasonData().playerPrestige()), OlympusTheme.PURPLE,
                TextDecoration.BOLD))
            .append(Component.newline());

        int ping = Math.max(0, viewer.getPing());
        Component footer = Component.newline()
            .append(Component.text("Jugadores  ", OlympusTheme.MUTED))
            .append(Component.text(Bukkit.getOnlinePlayers().size() + "/" + Bukkit.getMaxPlayers(),
                OlympusTheme.SUCCESS, TextDecoration.BOLD))
            .append(Component.text("   │   Ping  ", NamedTextColor.DARK_GRAY))
            .append(Component.text(ping + "ms", pingColor(ping), TextDecoration.BOLD))
            .append(Component.newline())
            .append(Component.text("Rango  ", OlympusTheme.MUTED))
            .append(Component.text(String.valueOf(profile.seasonData().rank()), OlympusTheme.MARBLE,
                TextDecoration.BOLD))
            .append(Component.text("   │   Prestigio  ", NamedTextColor.DARK_GRAY))
            .append(Component.text(String.valueOf(profile.seasonData().playerPrestige()), OlympusTheme.PURPLE,
                TextDecoration.BOLD))
            .append(Component.newline())
            .append(Component.text("✦  OLYMPUS  ✦", OlympusTheme.GOLD, TextDecoration.BOLD))
            .append(Component.newline());
        viewer.sendPlayerListHeaderAndFooter(header, footer);
    }

    private Identity identity(Player player, PlayerProfile profile) {
        if (player.hasPermission("olympus.staff.owner")) return new Identity("♛ OLYMPUS", OlympusTheme.GOLD, 0);
        if (player.hasPermission("olympus.staff.admin")) return new Identity("♜ ADMIN", OlympusTheme.DANGER, 10);
        if (player.hasPermission("olympus.staff.moderator")) return new Identity("⚔ MOD", TextColor.color(0x57D68D), 20);
        if (player.hasPermission("olympus.staff.helper")) return new Identity("✦ GUÍA", OlympusTheme.MARBLE, 30);
        VipTier tier = vip.activeTier(profile.accountData(), player::hasPermission);
        return switch (tier) {
            case ZEUS -> new Identity("⚡ ZEUS", OlympusTheme.GOLD, 40);
            case HADES -> new Identity("♜ HADES", TextColor.color(0xA970FF), 50);
            case POSEIDON -> new Identity("♆ POSEIDÓN", TextColor.color(0x35CBEF), 60);
            case SEMI_DIOS -> new Identity("✧ SEMI-DIOS", TextColor.color(0xF39CFF), 70);
            case NONE -> new Identity("MIEMBRO", OlympusTheme.MUTED, 100);
        };
    }

    private static Component tag(String label, TextColor color) {
        return Component.text("⟦ ", NamedTextColor.DARK_GRAY)
            .append(Component.text(label, color, TextDecoration.BOLD))
            .append(Component.text(" ⟧", NamedTextColor.DARK_GRAY));
    }

    private static TextColor pingColor(int ping) {
        if (ping <= 80) return OlympusTheme.SUCCESS;
        if (ping <= 160) return OlympusTheme.GOLD;
        return OlympusTheme.DANGER;
    }

    private record Identity(String label, TextColor color, int order) {}
}
