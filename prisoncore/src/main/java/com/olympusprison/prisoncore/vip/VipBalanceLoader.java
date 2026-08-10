package com.olympusprison.prisoncore.vip;

import com.olympusprison.prisoncore.player.VipTier;
import java.io.File;
import java.math.BigDecimal;
import java.util.EnumMap;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class VipBalanceLoader {
    private static final String RESOURCE = "balance/vip.yml";
    private VipBalanceLoader() {}

    public static VipService load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), RESOURCE);
        if (!file.isFile()) plugin.saveResource(RESOURCE, false);
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        if (yaml.getInt("config-version", -1) != 1) throw new IllegalStateException("Unsupported vip.yml config-version");
        EnumMap<VipTier, VipBenefits> values = new EnumMap<>(VipTier.class);
        for (VipTier tier : VipTier.values()) {
            ConfigurationSection section = yaml.getConfigurationSection("tiers." + tier.name());
            if (section == null) throw new IllegalStateException("Missing VIP tier: " + tier);
            values.put(tier, new VipBenefits(new BigDecimal(section.getString("money")),
                new BigDecimal(section.getString("tokens")), new BigDecimal(section.getString("pickaxe-xp")),
                section.getInt("private-vaults"), section.getInt("homes")));
        }
        return new VipService(values);
    }
}
