package com.olympusprison.prisoncore.economy;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import com.olympusprison.prisoncore.display.NumberFormatter;
import com.olympusprison.prisoncore.display.OlympusTheme;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class BalanceCommands {
    private BalanceCommands() {}

    public static void register(JavaPlugin plugin, PlayerService profiles) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register(Commands.literal("balance")
                .requires(source -> source.getSender().hasPermission("olympus.player.balance"))
                .executes(context -> show(context.getSource(), profiles, true)).build(),
                "Shows your Olympus Money balance", java.util.List.of("bal", "money"));
            event.registrar().register(Commands.literal("tokens")
                .requires(source -> source.getSender().hasPermission("olympus.player.tokens"))
                .executes(context -> show(context.getSource(), profiles, false)).build(),
                "Shows your Olympus Token balance");
        });
    }

    private static int show(CommandSourceStack source, PlayerService profiles, boolean money) {
        if (!(source.getSender() instanceof Player player)) {
            source.getSender().sendMessage(OlympusTheme.error("Este comando sólo puede usarlo un jugador."));
            return 0;
        }
        PlayerProfile profile = profiles.findOnline(player.getUniqueId()).orElse(null);
        if (profile == null) {
            player.sendMessage(OlympusTheme.error("Tu perfil todavía no está listo."));
            return 0;
        }
        String value = money ? "$" + NumberFormatter.compact(profile.seasonData().money())
            : NumberFormatter.compact(profile.seasonData().tokens());
        OlympusTheme.panel(player, money ? "ECONOMÍA" : "TOKENS", java.util.List.of(
            OlympusTheme.label(money ? "Dinero disponible" : "Tokens disponibles", value),
            Component.text(money ? "Usa tu dinero para subir de rango."
                : "Usa Tokens para mejorar tu pico y enchants.", OlympusTheme.MUTED)));
        return 1;
    }
}
