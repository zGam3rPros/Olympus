package com.olympusprison.prisoncore.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import java.util.List;

public final class MenuItems {
    private MenuItems() {}

    public static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack stack = new ItemStack(material);
        stack.editMeta(meta -> {
            meta.displayName(name);
            meta.lore(lore);
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        });
        return stack;
    }

    public static ItemStack filler(Material material) {
        return item(material, Component.text(" "), List.of());
    }

    public static Component lore(String text) {
        return Component.text(text, NamedTextColor.GRAY);
    }
}
