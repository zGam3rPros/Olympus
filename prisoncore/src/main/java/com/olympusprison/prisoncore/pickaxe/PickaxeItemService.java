package com.olympusprison.prisoncore.pickaxe;

import com.olympusprison.prisoncore.display.NumberFormatter;
import com.olympusprison.prisoncore.display.OlympusTheme;
import com.olympusprison.prisoncore.pickaxe.level.PickaxeExperienceService;
import com.olympusprison.prisoncore.player.PlayerProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

public final class PickaxeItemService {
    private final NamespacedKey boundKey;
    private final NamespacedKey ownerKey;
    private final PickaxeExperienceService experience;

    public PickaxeItemService(JavaPlugin plugin, PickaxeExperienceService experience) {
        this.boundKey = new NamespacedKey(plugin, "permanent_pickaxe");
        this.ownerKey = new NamespacedKey(plugin, "pickaxe_owner");
        this.experience = experience;
    }

    public ItemStack create(Player player, PlayerProfile profile) {
        var data = profile.seasonData().pickaxe();
        ItemStack item = new ItemStack(Material.NETHERITE_PICKAXE);
        item.editMeta(meta -> {
            meta.displayName(Component.text("✦ PICO DEL OLIMPO ✦", OlympusTheme.GOLD, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());
            lore.add(section("◈ IDENTIDAD"));
            lore.add(line("Dueño", player.getName(), OlympusTheme.IVORY));
            lore.add(dualLine("Prestigio", "P" + data.prestige(), OlympusTheme.PURPLE,
                "Nivel", NumberFormatter.compact(java.math.BigInteger.valueOf(data.level())), OlympusTheme.MARBLE));
            lore.add(Component.empty());
            lore.add(section("◈ PROGRESO"));
            lore.add(progress(data.level(), data.xp()));
            lore.add(line("Experiencia", xpText(data.level(), data.xp()), OlympusTheme.SUCCESS));
            lore.add(Component.empty());
            lore.add(section("◈ ENCANTAMIENTOS"));
            if (data.enchants().isEmpty()) {
                lore.add(Component.text("  Ninguno adquirido todavía", OlympusTheme.MUTED)
                    .decoration(TextDecoration.ITALIC, false));
            } else {
                data.enchants().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                    .forEach(entry -> lore.add(line(enchantName(entry.getKey()), "Nv. " + entry.getValue(),
                        OlympusTheme.MARBLE)));
            }
            if (data.selectedDestructiveEnchant() != null)
                lore.add(line("Estilo activo", enchantName(data.selectedDestructiveEnchant()), OlympusTheme.GOLD));
            if (!data.perks().isEmpty()) {
                lore.add(Component.empty());
                lore.add(section("◈ PODERES DE PRESTIGIO"));
                data.perks().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey())
                    .forEach(entry -> lore.add(line(perkName(entry.getKey()), "Nv. " + entry.getValue(),
                        OlympusTheme.PURPLE)));
            }
            if (data.unspentPrestigePoints() > 0)
                lore.add(line("Puntos de prestigio", String.valueOf(data.unspentPrestigePoints()), OlympusTheme.GOLD));
            lore.add(line("Bloques destruidos", NumberFormatter.compact(data.blocksMined()), OlympusTheme.IVORY));
            lore.add(Component.empty());
            lore.add(Component.text("➥ CLIC DERECHO", OlympusTheme.GOLD, TextDecoration.BOLD)
                .append(Component.text("  Abrir mejoras", OlympusTheme.IVORY))
                .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("✦ Vinculado a tu alma  •  Permanente", NamedTextColor.DARK_GRAY)
                .decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            meta.setUnbreakable(true);
            int efficiency = data.enchants().getOrDefault("EFFICIENCY", 0);
            if (efficiency > 0) {
                // Convert the prison level to a real enchantment so the client
                // calculates breaking speed correctly. Level 100 = Efficiency X.
                meta.addEnchant(Enchantment.EFFICIENCY, Math.max(1, (efficiency + 9) / 10), true);
            }
            meta.setEnchantmentGlintOverride(true);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_UNBREAKABLE,
                ItemFlag.HIDE_ADDITIONAL_TOOLTIP, ItemFlag.HIDE_ENCHANTS);
            meta.getPersistentDataContainer().set(boundKey, PersistentDataType.BYTE, (byte) 1);
            meta.getPersistentDataContainer().set(ownerKey, PersistentDataType.STRING,
                player.getUniqueId().toString());
        });
        return item;
    }

    public boolean isBound(ItemStack item) {
        return item != null && item.hasItemMeta()
            && item.getItemMeta().getPersistentDataContainer().has(boundKey, PersistentDataType.BYTE);
    }

    public boolean belongsTo(ItemStack item, UUID owner) {
        if (!isBound(item)) return false;
        String value = item.getItemMeta().getPersistentDataContainer().get(ownerKey, PersistentDataType.STRING);
        return owner.toString().equals(value);
    }

    public void ensure(Player player, PlayerProfile profile) {
        int first = -1;
        for (int slot = 0; slot < player.getInventory().getSize(); slot++) {
            ItemStack item = player.getInventory().getItem(slot);
            if (!isBound(item)) continue;
            if (!belongsTo(item, player.getUniqueId()) || first >= 0) {
                player.getInventory().setItem(slot, null);
            } else {
                first = slot;
            }
        }
        ItemStack current = create(player, profile);
        if (first >= 0) {
            player.getInventory().setItem(first, current);
            return;
        }
        int slot = player.getInventory().firstEmpty();
        if (slot < 0) slot = 0;
        player.getInventory().setItem(slot, current);
        player.sendMessage(OlympusTheme.info("Tu Pico del Olimpo fue restaurado."));
    }

    private String xpText(int level, java.math.BigInteger xp) {
        if (level >= 1000) return "MÁXIMO";
        return NumberFormatter.compact(xp) + " / " + NumberFormatter.compact(experience.requiredForNext(level)) + " XP";
    }

    private Component progress(int level, java.math.BigInteger xp) {
        if (level >= 1000) {
            return Component.text("▮▮▮▮▮▮▮▮▮▮▮▮", OlympusTheme.GOLD)
                .append(Component.text("  100%", OlympusTheme.GOLD, TextDecoration.BOLD))
                .decoration(TextDecoration.ITALIC, false);
        }
        java.math.BigInteger required = experience.requiredForNext(level);
        double fraction = required.signum() == 0 ? 1D : Math.min(1D, xp.doubleValue() / required.doubleValue());
        int filled = Math.max(0, Math.min(12, (int) Math.floor(fraction * 12D)));
        Component bar = Component.empty();
        for (int i = 0; i < 12; i++) {
            bar = bar.append(Component.text("▮", i < filled ? OlympusTheme.MARBLE : NamedTextColor.DARK_GRAY));
        }
        return bar.append(Component.text("  " + (int) Math.floor(fraction * 100D) + "%", OlympusTheme.IVORY,
                TextDecoration.BOLD))
            .decoration(TextDecoration.ITALIC, false);
    }

    private static Component section(String text) {
        return Component.text(text, OlympusTheme.GOLD, TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false);
    }

    private static Component line(String label, String value, net.kyori.adventure.text.format.TextColor color) {
        return Component.text("  " + label + "  ", OlympusTheme.MUTED)
            .append(Component.text(value, color, TextDecoration.BOLD))
            .decoration(TextDecoration.ITALIC, false);
    }

    private static Component dualLine(String firstLabel, String firstValue,
                                      net.kyori.adventure.text.format.TextColor firstColor,
                                      String secondLabel, String secondValue,
                                      net.kyori.adventure.text.format.TextColor secondColor) {
        return Component.text("  " + firstLabel + "  ", OlympusTheme.MUTED)
            .append(Component.text(firstValue, firstColor, TextDecoration.BOLD))
            .append(Component.text("   •   " + secondLabel + "  ", NamedTextColor.DARK_GRAY))
            .append(Component.text(secondValue, secondColor, TextDecoration.BOLD))
            .decoration(TextDecoration.ITALIC, false);
    }

    private static String enchantName(String key) {
        return switch (key) {
            case "EFFICIENCY" -> "Eficiencia";
            case "FORTUNE" -> "Fortuna";
            case "TOKEN_FINDER" -> "Buscador de Tokens";
            case "EXPLOSIVE" -> "Explosivo";
            case "KEY_FINDER" -> "Buscador de Llaves";
            case "TOKEN_GREED" -> "Avaricia de Tokens";
            case "LUCKY_MINING" -> "Minería Afortunada";
            case "EXCAVATION" -> "Excavación";
            case "LUCKY_BLOCK" -> "Bloque de la Suerte";
            case "MULTIPLIER" -> "Multiplicador";
            case "JACKHAMMER" -> "Martillo Neumático";
            case "TOKEN_STORM" -> "Tormenta de Tokens";
            case "KEY_STORM" -> "Tormenta de Llaves";
            case "JACKPOT" -> "Jackpot";
            default -> key;
        };
    }

    private static String perkName(String key) {
        return switch (key) {
            case "TOKEN_MASTERY" -> "Dominio de Tokens";
            case "KEY_HUNTER" -> "Cazador de Llaves";
            case "OVERCLOCK" -> "Overclock";
            case "LUCK" -> "Suerte Divina";
            case "DEVASTATION" -> "Devastación";
            default -> key;
        };
    }
}
