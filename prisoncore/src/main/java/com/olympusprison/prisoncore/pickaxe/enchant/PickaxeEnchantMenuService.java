package com.olympusprison.prisoncore.pickaxe.enchant;

import com.olympusprison.prisoncore.display.NumberFormatter;
import com.olympusprison.prisoncore.display.OlympusTheme;
import com.olympusprison.prisoncore.gui.MenuItems;
import com.olympusprison.prisoncore.gui.OlympusMenu;
import com.olympusprison.prisoncore.pickaxe.PickaxeItemService;
import com.olympusprison.prisoncore.player.PlayerProfile;
import com.olympusprison.prisoncore.player.PlayerService;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class PickaxeEnchantMenuService {
    private static final int[] SLOTS = {10, 11, 12, 13, 14, 15, 16, 28, 29, 30, 31, 32, 33, 34};
    private final PlayerService profiles;
    private final PickaxeEnchantCatalog catalog;
    private final PickaxeEnchantService purchases;
    private final PickaxeItemService pickaxeItems;

    public PickaxeEnchantMenuService(PlayerService profiles, PickaxeEnchantCatalog catalog,
                                     PickaxeEnchantService purchases, PickaxeItemService pickaxeItems) {
        this.profiles = profiles;
        this.catalog = catalog;
        this.purchases = purchases;
        this.pickaxeItems = pickaxeItems;
    }

    public void open(Player player, PlayerProfile profile) {
        OlympusMenu menu = new OlympusMenu(6,
            Component.text("✦ OLYMPUS • ENCANTAMIENTOS", OlympusTheme.GOLD, TextDecoration.BOLD));
        for (int slot = 0; slot < 54; slot++) menu.item(slot, MenuItems.filler(Material.BLACK_STAINED_GLASS_PANE));
        for (int slot : new int[]{0, 8, 45, 53}) menu.item(slot, MenuItems.filler(Material.CYAN_STAINED_GLASS_PANE));
        menu.item(4, MenuItems.item(Material.SUNFLOWER,
            Component.text("TUS TOKENS", OlympusTheme.GOLD, TextDecoration.BOLD), List.of(
                Component.text(NumberFormatter.compact(profile.seasonData().tokens()), OlympusTheme.IVORY,
                    TextDecoration.BOLD),
                Component.text("Elige una mejora para invertirlos.", OlympusTheme.MUTED))));

        List<PickaxeEnchantDefinition> definitions = catalog.all();
        for (int i = 0; i < Math.min(SLOTS.length, definitions.size()); i++) {
            PickaxeEnchantDefinition enchant = definitions.get(i);
            int slot = SLOTS[i];
            menu.item(slot, enchantItem(profile, enchant)).action(slot, (viewer, event) -> {
                PlayerProfile current = profiles.findOnline(viewer.getUniqueId()).orElse(null);
                if (current == null) return;
                boolean maximum = event.getClick().isKeyboardClick() || event.getClick().name().equals("MIDDLE");
                int amount = event.isShiftClick() ? 100 : event.isRightClick() ? 10 : 1;
                PickaxeEnchantService.Purchase result = purchases.buy(current, enchant, amount, maximum);
                if (!result.successful()) {
                    int level = current.seasonData().pickaxe().enchants().getOrDefault(enchant.key(), 0);
                    var pickaxe = current.seasonData().pickaxe();
                    if (!enchant.unlocked(pickaxe.prestige(), pickaxe.level())) viewer.sendMessage(
                        OlympusTheme.warning("Se desbloquea en P" + enchant.requiredPrestige() + " nivel "
                            + enchant.requiredLevel() + "."));
                    else if (level >= enchant.maximumLevel()) viewer.sendMessage(OlympusTheme.warning(
                        enchant.displayName() + " ya está al nivel máximo."));
                    else viewer.sendMessage(OlympusTheme.error("No tienes suficientes tokens para esta compra."));
                } else {
                    profiles.save(current).exceptionally(error -> {
                        viewer.sendMessage(OlympusTheme.error("La compra no pudo guardarse; contacta al Staff."));
                        return null;
                    });
                    pickaxeItems.ensure(viewer, current);
                    viewer.sendMessage(OlympusTheme.success("Compraste " + result.amount() + " nivel(es) de "
                        + enchant.displayName() + " por " + NumberFormatter.compact(result.cost()) + " tokens."));
                }
                open(viewer, current);
            });
        }
        destructiveSelector(menu, profile, 46, "EXPLOSIVE", "ESTILO EXPLOSIVO", Material.TNT);
        destructiveSelector(menu, profile, 52, "EXCAVATION", "ESTILO EXCAVACIÓN", Material.GOLDEN_PICKAXE);
        menu.item(49, MenuItems.item(Material.BARRIER,
            Component.text("CERRAR", OlympusTheme.DANGER, TextDecoration.BOLD),
            List.of(Component.text("Haz clic para cerrar.", OlympusTheme.MUTED))))
            .action(49, (viewer, event) -> viewer.closeInventory());
        player.openInventory(menu.getInventory());
    }

    private void destructiveSelector(OlympusMenu menu, PlayerProfile profile, int slot, String key,
                                     String name, Material material) {
        var data = profile.seasonData().pickaxe();
        boolean owned = data.enchants().getOrDefault(key, 0) > 0;
        boolean selected = key.equals(data.selectedDestructiveEnchant());
        menu.item(slot, MenuItems.item(owned ? material : Material.GRAY_DYE,
            Component.text(name, selected ? OlympusTheme.SUCCESS : OlympusTheme.MUTED, TextDecoration.BOLD),
            List.of(Component.text(selected ? "✔ ESTILO ACTIVO" : owned ? "▸ Haz clic para activar"
                : "Debes comprar al menos un nivel", selected ? OlympusTheme.SUCCESS : OlympusTheme.MUTED))))
            .action(slot, (viewer, event) -> {
                PlayerProfile current = profiles.findOnline(viewer.getUniqueId()).orElse(null);
                if (current == null) return;
                if (purchases.selectDestructive(current, key)) {
                    profiles.save(current); pickaxeItems.ensure(viewer, current);
                    viewer.sendMessage(OlympusTheme.success(name + " es ahora tu estilo destructivo activo."));
                } else viewer.sendMessage(OlympusTheme.warning("Primero debes comprar este encantamiento."));
                open(viewer, current);
            });
    }

    private ItemStack enchantItem(PlayerProfile profile, PickaxeEnchantDefinition enchant) {
        int level = profile.seasonData().pickaxe().enchants().getOrDefault(enchant.key(), 0);
        var pickaxe = profile.seasonData().pickaxe();
        boolean unlocked = enchant.unlocked(pickaxe.prestige(), pickaxe.level());
        boolean maximum = level >= enchant.maximumLevel();
        BigInteger one = maximum ? BigInteger.ZERO : purchases.quote(profile, enchant, 1).cost();
        ArrayList<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text(enchant.description(), OlympusTheme.IVORY));
        String effect = effectSummary(enchant.key(), level, enchant.maximumLevel());
        if (!effect.isBlank()) lore.add(Component.text(effect, OlympusTheme.SUCCESS));
        lore.add(Component.empty());
        lore.add(label("Desbloqueo", "P" + enchant.requiredPrestige() + " • Nivel " + enchant.requiredLevel(),
            unlocked ? OlympusTheme.SUCCESS : OlympusTheme.DANGER));
        lore.add(label("Nivel", level + " / " + enchant.maximumLevel(), OlympusTheme.MARBLE));
        lore.add(label("Siguiente nivel", maximum ? "MÁXIMO" : NumberFormatter.compact(one) + " tokens",
            maximum ? OlympusTheme.SUCCESS : OlympusTheme.GOLD));
        lore.add(Component.empty());
        if (!unlocked) {
            lore.add(Component.empty());
            lore.add(Component.text("✖ ENCANTAMIENTO BLOQUEADO", OlympusTheme.DANGER, TextDecoration.BOLD));
        } else if (!maximum) {
            lore.add(Component.text("▸ Izquierdo", OlympusTheme.MARBLE).append(Component.text("  Comprar 1", OlympusTheme.MUTED)));
            lore.add(Component.text("▸ Derecho", OlympusTheme.PURPLE).append(Component.text("  Comprar 10", OlympusTheme.MUTED)));
            lore.add(Component.text("▸ Shift", OlympusTheme.GOLD).append(Component.text("  Comprar 100", OlympusTheme.MUTED)));
            lore.add(Component.text("▸ Clic central", OlympusTheme.SUCCESS).append(Component.text("  Comprar MÁX.", OlympusTheme.MUTED)));
        }
        return MenuItems.item(unlocked ? enchant.material() : Material.GRAY_DYE,
            Component.text(enchant.displayName().toUpperCase(), !unlocked ? OlympusTheme.MUTED
                : maximum ? OlympusTheme.SUCCESS : OlympusTheme.GOLD, TextDecoration.BOLD), lore);
    }

    private static Component label(String label, String value, net.kyori.adventure.text.format.TextColor color) {
        return Component.text(label + "  ", OlympusTheme.MUTED).append(Component.text(value, color,
            TextDecoration.BOLD)).decoration(TextDecoration.ITALIC, false);
    }

    private static String effectSummary(String key, int level, int maximum) {
        double ratio = maximum <= 0 ? 0D : level / (double) maximum;
        return switch (key) {
            case "TOKEN_FINDER" -> String.format(java.util.Locale.ROOT, "Probabilidad actual: %.2f%%",
                level == 0 ? 0D : (20D + 40D * ratio));
            case "FORTUNE" -> String.format(java.util.Locale.ROOT, "Multiplicador actual: %.2fx", 1D + 4D * ratio);
            case "TOKEN_GREED" -> String.format(java.util.Locale.ROOT, "Tokens por proc: hasta %.2fx", 1D + 4D * ratio);
            case "EFFICIENCY" -> "Rango de velocidad: " + (level == 0 ? 0 : Math.min(5, 1 + (level - 1) / 20)) + "/5";
            case "EXPLOSIVE" -> level == 0 ? "Bloques adicionales: 0" : "Bloques adicionales: "
                + new int[]{0, 3, 5, 8, 12, 14}[Math.min(5, level)];
            case "OVERCLOCK" -> "";
            default -> level == 0 ? "" : String.format(java.util.Locale.ROOT, "Progreso de poder: %.1f%%", ratio * 100D);
        };
    }
}
