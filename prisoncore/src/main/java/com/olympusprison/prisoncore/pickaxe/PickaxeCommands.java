package com.olympusprison.prisoncore.pickaxe;

import com.olympusprison.prisoncore.display.OlympusTheme;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import com.olympusprison.prisoncore.pickaxe.enchant.PickaxeEnchantMenuService;

public final class PickaxeCommands {
    private PickaxeCommands() {}

    public static void register(JavaPlugin plugin, PlayerService profiles, PickaxeItemService items,
                                PickaxeMenuService menus, PickaxeEnchantMenuService enchantMenus) {
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(Commands.literal("pickaxe")
                .requires(source -> source.getSender().hasPermission("olympus.player.pickaxe"))
                .executes(context -> {
                    if (!(context.getSource().getSender() instanceof Player player)) {
                        context.getSource().getSender().sendMessage(OlympusTheme.error(
                            "Este comando sólo puede usarlo un jugador."));
                        return 0;
                    }
                    PlayerProfile profile = profiles.findOnline(player.getUniqueId()).orElse(null);
                    if (profile == null) {
                        player.sendMessage(OlympusTheme.error("Tu perfil todavía no está listo."));
                        return 0;
                    }
                    items.ensure(player, profile);
                    menus.open(player, profile);
                    return 1;
                }).build(), "Abre el Pico permanente del Olimpo", java.util.List.of("pico")));
        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(Commands.literal("encantos")
                .requires(source -> source.getSender().hasPermission("olympus.player.enchants"))
                .executes(context -> {
                    if (!(context.getSource().getSender() instanceof Player player)) return 0;
                    PlayerProfile profile = profiles.findOnline(player.getUniqueId()).orElse(null);
                    if (profile == null) {
                        player.sendMessage(OlympusTheme.error("Tu perfil todavía no está listo."));
                        return 0;
                    }
                    enchantMenus.open(player, profile);
                    return 1;
                }).build(), "Mejora los encantamientos del Pico del Olimpo",
                java.util.List.of("enchants", "encantamientos")));
    }
}
