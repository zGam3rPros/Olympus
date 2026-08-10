package com.olympusprison.prisoncore.mining;

import com.olympusprison.prisoncore.pickaxe.level.PickaxeExperienceService;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.math.BigInteger;

public final class MiningBalanceLoader {
    private MiningBalanceLoader() {}

    public static LoadedMiningBalance load(JavaPlugin plugin) {
        YamlConfiguration mining = loadFile(plugin, "balance/mining.yml");
        YamlConfiguration pickaxe = loadFile(plugin, "balance/pickaxe.yml");
        YamlConfiguration enchants = loadFile(plugin, "balance/enchants.yml");
        return new LoadedMiningBalance(
            new MiningEngine(new BigInteger(require(mining, "base-block-value")),
                new BigInteger(require(mining, "base-pickaxe-xp-per-block")),
                new BigInteger(require(mining, "base-tokens-per-block")),
                enchants.getDouble("token-finder.minimum-chance"),
                enchants.getDouble("token-finder.maximum-chance"),
                () -> java.util.concurrent.ThreadLocalRandom.current().nextDouble(),
                new PickaxeProcBalance(
                    enchants.getDouble("proc-chances.key-finder.minimum"), enchants.getDouble("proc-chances.key-finder.maximum"),
                    enchants.getDouble("proc-chances.lucky-mining.minimum"), enchants.getDouble("proc-chances.lucky-mining.maximum"),
                    enchants.getDouble("proc-chances.lucky-block.minimum"), enchants.getDouble("proc-chances.lucky-block.maximum"),
                    enchants.getDouble("proc-chances.multiplier.minimum"), enchants.getDouble("proc-chances.multiplier.maximum"),
                    enchants.getDouble("proc-chances.token-storm.minimum"), enchants.getDouble("proc-chances.token-storm.maximum"),
                    enchants.getDouble("proc-chances.key-storm.minimum"), enchants.getDouble("proc-chances.key-storm.maximum"),
                    enchants.getDouble("proc-chances.jackpot.minimum"), enchants.getDouble("proc-chances.jackpot.maximum"),
                    enchants.getInt("proc-chances.storm-duration-seconds", 10))),
            new PickaxeExperienceService(pickaxe.getInt("max-level"),
                pickaxe.getDouble("xp-formula.base"), pickaxe.getDouble("xp-formula.linear"),
                pickaxe.getDouble("xp-formula.quadratic")));
    }

    private static YamlConfiguration loadFile(JavaPlugin plugin, String path) {
        File file = new File(plugin.getDataFolder(), path);
        if (!file.isFile()) plugin.saveResource(path, false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (yaml.getInt("config-version", -1) != 1) throw new IllegalStateException("Unsupported " + path + " version");
        return yaml;
    }

    private static String require(YamlConfiguration yaml, String path) {
        Object value = yaml.get(path);
        if (value == null) throw new IllegalStateException("Missing balance value: " + path);
        return value.toString();
    }

    public record LoadedMiningBalance(MiningEngine engine, PickaxeExperienceService pickaxeExperience) {}
}
