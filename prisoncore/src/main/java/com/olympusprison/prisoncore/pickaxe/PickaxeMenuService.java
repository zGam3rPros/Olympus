package com.olympusprison.prisoncore.pickaxe;

import com.olympusprison.prisoncore.display.NumberFormatter;
import com.olympusprison.prisoncore.display.OlympusTheme;
import com.olympusprison.prisoncore.gui.MenuItems;
import com.olympusprison.prisoncore.gui.OlympusMenu;
import com.olympusprison.prisoncore.pickaxe.level.PickaxeExperienceService;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.pickaxe.enchant.PickaxeEnchantMenuService;
import com.olympusprison.prisoncore.pickaxe.prestige.PickaxePrestigeMenuService;
import java.math.BigInteger;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;

public final class PickaxeMenuService {
    private final PickaxeItemService items;
    private final PickaxeExperienceService experience;
    private PickaxeEnchantMenuService enchantMenus;
    private PickaxePrestigeMenuService prestigeMenus;

    public PickaxeMenuService(PickaxeItemService items, PickaxeExperienceService experience) {
        this.items = items;
        this.experience = experience;
    }

    public void setEnchantMenus(PickaxeEnchantMenuService enchantMenus) {
        this.enchantMenus = enchantMenus;
    }

    public void setPrestigeMenus(PickaxePrestigeMenuService prestigeMenus) {
        this.prestigeMenus = prestigeMenus;
    }

    public void open(Player player, PlayerProfile profile) {
        items.ensure(player, profile);
        var data = profile.seasonData().pickaxe();
        OlympusMenu menu = new OlympusMenu(5,
            Component.text("✦ OLYMPUS • PICO PERMANENTE", OlympusTheme.GOLD, TextDecoration.BOLD));
        for (int slot = 0; slot < 45; slot++) menu.item(slot, MenuItems.filler(Material.BLACK_STAINED_GLASS_PANE));

        menu.item(13, items.create(player, profile));
        menu.item(20, MenuItems.item(Material.EXPERIENCE_BOTTLE,
            Component.text("PROGRESIÓN", OlympusTheme.MARBLE, TextDecoration.BOLD), List.of(
                MenuItems.lore("Nivel: " + data.level() + "/1000"),
                MenuItems.lore("XP: " + NumberFormatter.compact(data.xp()) + "/" + nextXp(data.level())),
                MenuItems.lore("Prestige del pico: P" + data.prestige()),
                progress(data.level(), data.xp()))));
        menu.item(22, MenuItems.item(Material.LAPIS_LAZULI,
            Component.text("ENCANTAMIENTOS", OlympusTheme.PURPLE, TextDecoration.BOLD), List.of(
                MenuItems.lore("Mejoras compradas: " + data.enchants().size()),
                Component.text("▸ Haz clic para mejorar tu pico", OlympusTheme.GOLD))))
            .action(22, (viewer, event) -> {
                if (enchantMenus != null) enchantMenus.open(viewer, profile);
            });
        menu.item(24, MenuItems.item(Material.NETHER_STAR,
            Component.text("PRESTIGE DEL PICO", OlympusTheme.GOLD, TextDecoration.BOLD), List.of(
                MenuItems.lore("Prestige actual: P" + data.prestige() + "/P10"),
                MenuItems.lore("Puntos disponibles: " + data.unspentPrestigePoints()),
                Component.text("▸ Haz clic para abrir Prestigio y Perks", OlympusTheme.GOLD))))
            .action(24, (viewer, event) -> {
                if (prestigeMenus != null) prestigeMenus.open(viewer, profile);
            });
        menu.item(40, MenuItems.item(Material.BARRIER, Component.text("CERRAR", OlympusTheme.DANGER,
            TextDecoration.BOLD), List.of(MenuItems.lore("Cerrar este menú"))))
            .action(40, (viewer, event) -> viewer.closeInventory());
        player.openInventory(menu.getInventory());
    }

    private String nextXp(int level) {
        return level >= 1000 ? "MÁXIMO" : NumberFormatter.compact(experience.requiredForNext(level));
    }

    private Component progress(int level, BigInteger xp) {
        if (level >= 1000) return Component.text("▰▰▰▰▰▰▰▰▰▰ 100%", OlympusTheme.SUCCESS);
        double ratio = xp.doubleValue() / Math.max(1.0, experience.requiredForNext(level).doubleValue());
        return OlympusTheme.progress(ratio);
    }
}
