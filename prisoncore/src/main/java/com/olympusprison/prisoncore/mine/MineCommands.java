package com.olympusprison.prisoncore.mine;

import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class MineCommands {
    private MineCommands() {}

    public static void register(JavaPlugin plugin, PlayerService profiles, MineService mines,
                                MineMenuService menu) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(Commands.literal("mine")
                .requires(source -> source.getSender().hasPermission("olympus.player.mine"))
                .executes(context -> {
                    if (!(context.getSource().getSender() instanceof Player player)) {
                        context.getSource().getSender().sendMessage(com.olympusprison.prisoncore.display.OlympusTheme.error(
                            "Este comando sólo puede usarlo un jugador."));
                        return 0;
                    }
                    PlayerProfile profile = profiles.findOnline(player.getUniqueId()).orElse(null);
                    if (profile == null) {
                        player.sendMessage(com.olympusprison.prisoncore.display.OlympusTheme.error("Tu perfil todavía no está listo."));
                        return 0;
                    }
                    menu.open(player, profile);
                    return 1;
                }).build(), "Allocates or opens your private Olympus mine", java.util.List.of("mina")));
    }
}
