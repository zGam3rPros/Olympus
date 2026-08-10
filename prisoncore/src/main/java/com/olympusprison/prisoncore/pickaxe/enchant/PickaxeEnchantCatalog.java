package com.olympusprison.prisoncore.pickaxe.enchant;

import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class PickaxeEnchantCatalog {
    private final Map<String, PickaxeEnchantDefinition> definitions;

    private PickaxeEnchantCatalog(Map<String, PickaxeEnchantDefinition> definitions) {
        this.definitions = Map.copyOf(definitions);
    }

    public static PickaxeEnchantCatalog load(JavaPlugin plugin) {
        java.io.File file = new java.io.File(plugin.getDataFolder(), "balance/enchants.yml");
        if (!file.exists()) plugin.saveResource("balance/enchants.yml", false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("enchants");
        if (root == null) throw new IllegalStateException("Missing enchants section");
        Map<String, PickaxeEnchantDefinition> result = new LinkedHashMap<>();
        for (String key : root.getKeys(false)) {
            ConfigurationSection value = root.getConfigurationSection(key);
            if (value == null) continue;
            result.put(key, new PickaxeEnchantDefinition(key, value.getString("name", key),
                Material.valueOf(value.getString("material", "BOOK")), value.getInt("max-level"),
                new BigInteger(value.getString("target-max-cost", "1")), value.getDouble("cost-exponent", 1.35),
                value.getInt("unlock.prestige"), value.getInt("unlock.level", 1),
                value.getString("description", "")));
        }
        if (result.isEmpty()) throw new IllegalStateException("At least one pickaxe enchant is required");
        return new PickaxeEnchantCatalog(result);
    }

    public List<PickaxeEnchantDefinition> all() { return List.copyOf(definitions.values()); }
}
