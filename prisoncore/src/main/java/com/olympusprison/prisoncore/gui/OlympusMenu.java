package com.olympusprison.prisoncore.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;

public final class OlympusMenu implements InventoryHolder {
    private final Inventory inventory;
    private final Map<Integer, BiConsumer<Player, InventoryClickEvent>> actions = new HashMap<>();

    public OlympusMenu(int rows, Component title) {
        inventory = Bukkit.createInventory(this, rows * 9, title);
    }

    public OlympusMenu item(int slot, ItemStack item) {
        inventory.setItem(slot, item);
        return this;
    }

    public OlympusMenu action(int slot, BiConsumer<Player, InventoryClickEvent> action) {
        actions.put(slot, action);
        return this;
    }

    public void click(int slot, Player player, InventoryClickEvent event) {
        BiConsumer<Player, InventoryClickEvent> action = actions.get(slot);
        if (action != null) action.accept(player, event);
    }

    @Override public Inventory getInventory() { return inventory; }
}
