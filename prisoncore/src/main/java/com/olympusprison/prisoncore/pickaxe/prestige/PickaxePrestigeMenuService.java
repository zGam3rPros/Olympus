package com.olympusprison.prisoncore.pickaxe.prestige;

import com.olympusprison.prisoncore.display.OlympusTheme;
import com.olympusprison.prisoncore.gui.MenuItems;
import com.olympusprison.prisoncore.gui.OlympusMenu;
import com.olympusprison.prisoncore.pickaxe.PickaxeItemService;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class PickaxePrestigeMenuService {
    private final PlayerService profiles;
    private final PickaxePrestigeService prestige;
    private final PrestigePerkService perks;
    private final PickaxeItemService items;

    public PickaxePrestigeMenuService(PlayerService profiles, PickaxePrestigeService prestige,
                                      PrestigePerkService perks, PickaxeItemService items) {
        this.profiles = profiles; this.prestige = prestige; this.perks = perks; this.items = items;
    }

    public void open(Player player, PlayerProfile profile) {
        var data = profile.seasonData().pickaxe();
        OlympusMenu menu = new OlympusMenu(6,
            Component.text("✦ OLYMPUS • PRESTIGIO DEL PICO", OlympusTheme.GOLD, TextDecoration.BOLD));
        for (int i = 0; i < 54; i++) menu.item(i, MenuItems.filler(Material.BLACK_STAINED_GLASS_PANE));
        menu.item(4, MenuItems.item(Material.NETHER_STAR,
            Component.text("P" + data.prestige() + " • " + data.unspentPrestigePoints() + " PUNTOS",
                OlympusTheme.GOLD, TextDecoration.BOLD), List.of(
                MenuItems.lore("Nivel del pico: " + data.level() + "/1000"),
                MenuItems.lore("Cada Prestige entrega 1 punto."))));

        perk(menu, profile, 19, "TOKEN_MASTERY", "DOMINIO DE TOKENS", Material.SUNFLOWER,
            "+20% tokens por activación por nivel");
        perk(menu, profile, 21, "KEY_HUNTER", "CAZADOR DE LLAVES", Material.TRIPWIRE_HOOK,
            "Mejora frecuencia y calidad de llaves");
        perk(menu, profile, 23, "OVERCLOCK", "OVERCLOCK", Material.REDSTONE,
            "+10/20/35/55/80% XP del pico");
        perk(menu, profile, 25, "LUCK", "SUERTE DIVINA", Material.RABBIT_FOOT,
            "Mejora procs y recompensas raras");
        perk(menu, profile, 31, "DEVASTATION", "DEVASTACIÓN", Material.TNT,
            "Requiere P4 y Excavación IV");

        boolean ready = data.level() >= 1000 && data.prestige() < 10;
        menu.item(40, MenuItems.item(ready ? Material.NETHERITE_UPGRADE_SMITHING_TEMPLATE : Material.GRAY_DYE,
            Component.text(ready ? "PRESTIGIAR AHORA" : "PRESTIGIO BLOQUEADO",
                ready ? OlympusTheme.SUCCESS : OlympusTheme.MUTED, TextDecoration.BOLD), List.of(
                MenuItems.lore("Requiere nivel 1000."),
                MenuItems.lore("Nivel y XP se reinician; enchants y tokens se conservan."),
                ready ? Component.text("▸ Haz clic para confirmar", OlympusTheme.GOLD)
                    : Component.text("Progreso: " + data.level() + "/1000", OlympusTheme.MUTED))))
            .action(40, (viewer, event) -> {
                PlayerProfile current = profiles.findOnline(viewer.getUniqueId()).orElse(null);
                if (current == null) return;
                if (current.seasonData().pickaxe().level() < 1000)
                    viewer.sendMessage(OlympusTheme.warning("Tu pico debe alcanzar el nivel 1000."));
                else openPrestigeConfirmation(viewer, current);
            });
        boolean canRespec = data.freeRespecAvailable();
        menu.item(42, MenuItems.item(canRespec ? Material.ECHO_SHARD : Material.GRAY_DYE,
            Component.text("RESETEAR PUNTOS", canRespec ? OlympusTheme.PURPLE : OlympusTheme.MUTED,
                TextDecoration.BOLD), List.of(
                MenuItems.lore(canRespec ? "Tienes el Respec gratuito de P10."
                    : "Requiere un Respec Token."),
                MenuItems.lore("Devuelve todos los puntos gastados."),
                Component.text(canRespec ? "▸ Haz clic para usarlo" : "Los Tokens adicionales serán recompensas raras.",
                    canRespec ? OlympusTheme.GOLD : OlympusTheme.MUTED))))
            .action(42, (viewer, event) -> {
                PlayerProfile current = profiles.findOnline(viewer.getUniqueId()).orElse(null);
                if (current == null) return;
                if (!current.seasonData().pickaxe().freeRespecAvailable())
                    viewer.sendMessage(OlympusTheme.warning("Necesitas un Respec Token."));
                else openRespecConfirmation(viewer, current);
            });
        menu.item(49, MenuItems.item(Material.BARRIER, Component.text("CERRAR", OlympusTheme.DANGER,
            TextDecoration.BOLD), List.of(MenuItems.lore("Cerrar menú"))))
            .action(49, (viewer, event) -> viewer.closeInventory());
        player.openInventory(menu.getInventory());
    }

    private void openPrestigeConfirmation(Player player, PlayerProfile profile) {
        OlympusMenu menu = confirmation("CONFIRMAR PRESTIGIO",
            "Nivel y XP volverán al inicio.", "Enchants, Tokens y stats se conservarán.");
        menu.action(11, (viewer, event) -> open(viewer, profile));
        menu.action(15, (viewer, event) -> {
            PlayerProfile current = profiles.findOnline(viewer.getUniqueId()).orElse(null);
            if (current == null) return;
            var result = prestige.prestige(current);
            if (result == PickaxePrestigeService.Status.SUCCESS) {
                profiles.save(current); items.ensure(viewer, current);
                viewer.sendMessage(OlympusTheme.success("Tu Pico del Olimpo ascendió a P"
                    + current.seasonData().pickaxe().prestige() + ". Recibiste 1 Punto de Prestigio."));
            } else viewer.sendMessage(OlympusTheme.warning(result == PickaxePrestigeService.Status.MAXIMUM
                ? "Tu pico ya alcanzó P10." : "Tu pico debe alcanzar el nivel 1000."));
            open(viewer, current);
        });
        player.openInventory(menu.getInventory());
    }

    private void openRespecConfirmation(Player player, PlayerProfile profile) {
        OlympusMenu menu = confirmation("CONFIRMAR RESPEC", "Se consumirá tu Respec gratuito de P10.",
            "Todos los puntos gastados serán devueltos.");
        menu.action(11, (viewer, event) -> open(viewer, profile));
        menu.action(15, (viewer, event) -> {
            PlayerProfile current = profiles.findOnline(viewer.getUniqueId()).orElse(null);
            if (current == null) return;
            PrestigePerkService.Status result = perks.respec(current);
            if (result == PrestigePerkService.Status.SUCCESS) {
                profiles.save(current); items.ensure(viewer, current);
                viewer.sendMessage(OlympusTheme.success("Tus Puntos de Prestigio fueron devueltos."));
            } else viewer.sendMessage(OlympusTheme.warning(result == PrestigePerkService.Status.NOTHING_TO_RESET
                ? "No tienes puntos gastados." : "Necesitas un Respec Token."));
            open(viewer, current);
        });
        player.openInventory(menu.getInventory());
    }

    private OlympusMenu confirmation(String title, String first, String second) {
        OlympusMenu menu = new OlympusMenu(3, Component.text("✦ OLYMPUS • " + title,
            OlympusTheme.GOLD, TextDecoration.BOLD));
        for (int i = 0; i < 27; i++) menu.item(i, MenuItems.filler(Material.BLACK_STAINED_GLASS_PANE));
        menu.item(13, MenuItems.item(Material.NETHER_STAR, Component.text(title, OlympusTheme.GOLD,
            TextDecoration.BOLD), List.of(MenuItems.lore(first), MenuItems.lore(second))));
        menu.item(11, MenuItems.item(Material.RED_CONCRETE, Component.text("CANCELAR", OlympusTheme.DANGER,
            TextDecoration.BOLD), List.of(MenuItems.lore("Volver sin realizar cambios."))));
        menu.item(15, MenuItems.item(Material.LIME_CONCRETE, Component.text("CONFIRMAR", OlympusTheme.SUCCESS,
            TextDecoration.BOLD), List.of(MenuItems.lore("Esta acción se guardará inmediatamente."))));
        return menu;
    }

    private void perk(OlympusMenu menu, PlayerProfile profile, int slot, String key, String name,
                      Material material, String description) {
        int level = profile.seasonData().pickaxe().perks().getOrDefault(key, 0);
        menu.item(slot, MenuItems.item(material, Component.text(name, OlympusTheme.PURPLE, TextDecoration.BOLD),
            List.of(MenuItems.lore(description), MenuItems.lore("Nivel: " + level + "/5"),
                Component.text(level >= 5 ? "✔ MÁXIMO" : "▸ Cuesta 1 Punto de Prestigio",
                    level >= 5 ? OlympusTheme.SUCCESS : OlympusTheme.GOLD))))
            .action(slot, (viewer, event) -> {
                PlayerProfile current = profiles.findOnline(viewer.getUniqueId()).orElse(null);
                if (current == null) return;
                PrestigePerkService.Status result = perks.upgrade(current, key);
                if (result == PrestigePerkService.Status.SUCCESS) {
                    profiles.save(current); items.ensure(viewer, current);
                    viewer.sendMessage(OlympusTheme.success(name + " subió de nivel."));
                } else viewer.sendMessage(OlympusTheme.warning(switch (result) {
                    case NO_POINTS -> "No tienes Puntos de Prestigio disponibles.";
                    case LOCKED -> "Devastación requiere Pico P4 y Excavación IV.";
                    case MAXIMUM -> "Esta rama ya está al máximo.";
                    default -> "No se pudo mejorar esta rama.";
                }));
                open(viewer, current);
            });
    }
}
