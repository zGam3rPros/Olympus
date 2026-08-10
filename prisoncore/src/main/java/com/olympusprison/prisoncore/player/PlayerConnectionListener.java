package com.olympusprison.prisoncore.player;

import com.olympusprison.prisoncore.PrisonCorePlugin;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import com.olympusprison.prisoncore.display.OlympusTheme;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;

public final class PlayerConnectionListener implements Listener {
    private final PlayerService playerService;
    private final PrisonCorePlugin plugin;
    private final Map<UUID, CompletableFuture<PlayerProfile>> pendingLoads = new ConcurrentHashMap<>();

    public PlayerConnectionListener(PlayerService playerService, PrisonCorePlugin plugin) {
        this.playerService = playerService;
        this.plugin = plugin;
    }

    @EventHandler
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        CompletableFuture<PlayerProfile> future = playerService.load(event.getUniqueId(), event.getName());
        pendingLoads.put(event.getUniqueId(), future);
        try {
            future.join();
        } catch (Exception exception) {
            pendingLoads.remove(event.getUniqueId());
            event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                com.olympusprison.prisoncore.display.OlympusTheme.error(
                    "No pudimos cargar tu perfil de forma segura. Intenta entrar nuevamente."));
            plugin.getLogger().log(java.util.logging.Level.SEVERE,
                "Profile load failed for " + event.getUniqueId(), exception);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        pendingLoads.remove(event.getPlayer().getUniqueId());
        PlayerProfile profile = playerService.findOnline(event.getPlayer().getUniqueId()).orElse(null);
        event.joinMessage(Component.text("✦ ", OlympusTheme.MARBLE)
            .append(Component.text(event.getPlayer().getName(), OlympusTheme.IVORY, TextDecoration.BOLD))
            .append(Component.text(" ha regresado al Olimpo.", OlympusTheme.MUTED)));
        if (profile != null) {
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> OlympusTheme.panel(
                event.getPlayer(), "BIENVENIDO AL OLIMPO", java.util.List.of(
                    Component.text("Que tu ascenso continúe, ", OlympusTheme.MUTED)
                        .append(Component.text(event.getPlayer().getName(), OlympusTheme.IVORY, TextDecoration.BOLD))
                        .append(Component.text(".", OlympusTheme.MUTED)),
                    OlympusTheme.label("Rango actual", String.valueOf(profile.seasonData().rank())),
                    OlympusTheme.label("Prestigio", String.valueOf(profile.seasonData().playerPrestige())),
                    Component.text("Usa /mina para continuar tu progreso.", OlympusTheme.MARBLE)
                )), 10L);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID uuid = event.getPlayer().getUniqueId();
        pendingLoads.remove(uuid);
        playerService.unload(uuid).exceptionally(exception -> {
            plugin.getLogger().log(java.util.logging.Level.SEVERE,
                "Profile save failed for " + uuid, exception);
            return null;
        });
    }
}
