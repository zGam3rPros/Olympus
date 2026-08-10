package com.olympusprison.prisoncore.progression.playerprestige;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.math.BigDecimal;
import java.math.BigInteger;

public final class PlayerPrestigeBalanceLoader {
    private static final String RESOURCE = "balance/prestige.yml";
    private PlayerPrestigeBalanceLoader() {}

    public static PlayerPrestigeMultiplierCalculator loadMultiplier(JavaPlugin plugin) {
        return load(plugin).multipliers();
    }

    public static LoadedPlayerPrestigeBalance load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), RESOURCE);
        if (!file.isFile()) plugin.saveResource(RESOURCE, false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (yaml.getInt("config-version", -1) != 1
            || !"EXPONENTIAL_INTERPOLATION".equals(yaml.getString("money-multiplier-formula.type"))) {
            throw new IllegalStateException("Unsupported prestige.yml multiplier configuration");
        }
        if (!"GEOMETRIC".equals(yaml.getString("cost-formula.type"))) {
            throw new IllegalStateException("Unsupported prestige.yml cost configuration");
        }
        int maximum = yaml.getInt("max-prestige");
        PlayerPrestigeMultiplierCalculator multipliers = new PlayerPrestigeMultiplierCalculator(maximum,
            new BigDecimal(yaml.get("money-multiplier-formula.prestige-0").toString()),
            new BigDecimal(yaml.get("money-multiplier-formula.prestige-100").toString()));
        PlayerPrestigeCostCalculator costs = new PlayerPrestigeCostCalculator(
            new BigInteger(yaml.get("cost-formula.base-cost").toString()),
            new BigDecimal(yaml.get("cost-formula.growth-per-prestige").toString()));
        return new LoadedPlayerPrestigeBalance(maximum, multipliers, costs);
    }

    public record LoadedPlayerPrestigeBalance(int maximumPrestige,
                                               PlayerPrestigeMultiplierCalculator multipliers,
                                               PlayerPrestigeCostCalculator costs) {}
}
