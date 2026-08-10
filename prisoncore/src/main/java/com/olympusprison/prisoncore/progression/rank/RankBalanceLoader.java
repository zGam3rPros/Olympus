package com.olympusprison.prisoncore.progression.rank;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.math.BigDecimal;
import java.math.BigInteger;

public final class RankBalanceLoader {
    private static final String RESOURCE = "balance/ranks.yml";

    private RankBalanceLoader() {}

    public static RankCatalog load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), RESOURCE);
        if (!file.isFile()) plugin.saveResource(RESOURCE, false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (yaml.getInt("config-version", -1) != 1) {
            throw new IllegalStateException("Unsupported ranks.yml config-version");
        }
        if (!"GEOMETRIC".equals(yaml.getString("cost-formula.type"))) {
            throw new IllegalStateException("Unsupported Rank cost formula");
        }
        if (!"EXPONENTIAL_INTERPOLATION".equals(yaml.getString("sale-multiplier-formula.type"))) {
            throw new IllegalStateException("Unsupported Rank multiplier formula");
        }
        RankCostCalculator costs = new RankCostCalculator(
            new BigInteger(require(yaml, "cost-formula.base-cost")),
            new BigDecimal(require(yaml, "cost-formula.growth-per-rank")));
        RankMultiplierCalculator multipliers = new RankMultiplierCalculator(
            new BigDecimal(require(yaml, "sale-multiplier-formula.rank-a")),
            new BigDecimal(require(yaml, "sale-multiplier-formula.rank-z")));
        return new RankCatalog(costs, multipliers);
    }

    private static String require(YamlConfiguration yaml, String path) {
        Object value = yaml.get(path);
        if (value == null) throw new IllegalStateException("Missing ranks.yml value: " + path);
        return value.toString();
    }
}
