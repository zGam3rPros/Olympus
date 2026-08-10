package com.olympusprison.prisoncore.mine;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;

public final class MineBalanceLoader {
    private static final String RESOURCE = "balance/mines.yml";

    private MineBalanceLoader() {}

    public static LoadedMineBalance load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), RESOURCE);
        if (!file.isFile()) plugin.saveResource(RESOURCE, false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (yaml.getInt("config-version", -1) != 1) throw new IllegalStateException("Unsupported mines.yml version");
        return new LoadedMineBalance(
            new MineGrid(yaml.getInt("grid-columns"), yaml.getInt("cell-spacing"), yaml.getInt("center-y")),
            new MineSizeCalculator(yaml.getInt("size.prestige-0"), yaml.getInt("size.prestige-100"),
                yaml.getInt("size.maximum-player-prestige")),
            yaml.getInt("reset.remaining-threshold-percent"),
            yaml.getInt("reset.maximum-blocks-per-tick"));
    }

    public record LoadedMineBalance(MineGrid grid, MineSizeCalculator sizes,
                                    int resetThresholdPercent, int maximumBlocksPerTick) {}
}
