package com.olympusprison.prisoncore.pickaxe.mining;

import com.olympusprison.prisoncore.mine.MineRegion;
import com.olympusprison.prisoncore.player.PickaxeData;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;

public final class PickaxeWorldEffectService {
    private static final int[] EXPLOSIVE_BLOCKS = {0, 3, 5, 8, 12, 14};
    private final double[] explosiveChances;
    private final double[] excavationChances;
    private final double[] devastationChances;
    private final double jackhammerMinimumChance;
    private final double jackhammerMaximumChance;

    public PickaxeWorldEffectService(JavaPlugin plugin) {
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(
            new File(plugin.getDataFolder(), "balance/enchants.yml"));
        explosiveChances = values(yaml, "world-effects.explosive-chance-by-level", 5,
            new double[]{.10, .18, .27, .36, .45});
        excavationChances = values(yaml, "world-effects.excavation-chance-by-level", 4,
            new double[]{.10, .20, .30, .40});
        devastationChances = values(yaml, "world-effects.devastation-chance-by-level", 5,
            new double[]{.20, .30, .40, .50, .60});
        jackhammerMinimumChance = yaml.getDouble("world-effects.jackhammer-minimum-chance", .01D);
        jackhammerMaximumChance = yaml.getDouble("world-effects.jackhammer-maximum-chance", .12D);
    }

    public Effect activate(Player player, Block origin, MineRegion mine, PickaxeData pickaxe) {
        Effect jackhammer = jackhammer(player, origin, mine, pickaxe);
        if (!jackhammer.blocks().isEmpty()) return jackhammer;
        String selected = pickaxe.selectedDestructiveEnchant();
        if ("EXPLOSIVE".equals(selected)) return explosive(player, origin, mine, pickaxe);
        if ("EXCAVATION".equals(selected)) return excavation(player, origin, mine, pickaxe);
        return Effect.none();
    }

    private Effect explosive(Player player, Block origin, MineRegion mine, PickaxeData pickaxe) {
        int level = Math.min(5, pickaxe.enchants().getOrDefault("EXPLOSIVE", 0));
        if (level == 0 || ThreadLocalRandom.current().nextDouble() >= explosiveChances[level - 1]) return Effect.none();
        int target = EXPLOSIVE_BLOCKS[level];
        int radius = level < 3 ? 2 : 3;
        HashSet<Block> blocks = new HashSet<>();
        for (int attempts = 0; attempts < target * 12 && blocks.size() < target; attempts++) {
            int x = origin.getX() + ThreadLocalRandom.current().nextInt(-radius, radius + 1);
            int y = origin.getY() + ThreadLocalRandom.current().nextInt(-radius, radius + 1);
            int z = origin.getZ() + ThreadLocalRandom.current().nextInt(-radius, radius + 1);
            add(blocks, origin, mine, x, y, z);
        }
        if (!blocks.isEmpty()) {
            player.getWorld().spawnParticle(Particle.EXPLOSION, origin.getLocation().add(.5, .5, .5), 1);
            player.playSound(player.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, .45F, 1.35F);
        }
        return new Effect(List.copyOf(blocks), 0.70D, "EXPLOSIVO");
    }

    private Effect excavation(Player player, Block origin, MineRegion mine, PickaxeData pickaxe) {
        int level = Math.min(4, pickaxe.enchants().getOrDefault("EXCAVATION", 0));
        if (level == 0) return Effect.none();
        int devastation = pickaxe.perks().getOrDefault("DEVASTATION", 0);
        double chance = devastation > 0 ? devastationChances[Math.min(5, devastation) - 1]
            : excavationChances[level - 1];
        if (ThreadLocalRandom.current().nextDouble() >= chance) return Effect.none();
        int size = devastation > 0 ? new int[]{0, 5, 6, 6, 7, 8}[devastation]
            : new int[]{0, 4, 5, 6, 7}[level];
        ArrayList<Block> blocks = new ArrayList<>();
        int start = -(size / 2);
        for (int dx = start; dx < start + size; dx++) for (int dz = start; dz < start + size; dz++)
            add(blocks, origin, mine, origin.getX() + dx, origin.getY(), origin.getZ() + dz);
        if (!blocks.isEmpty()) {
            player.getWorld().spawnParticle(Particle.ENCHANT, origin.getLocation().add(.5, .8, .5), 35,
                size / 3D, .25D, size / 3D, .05D);
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, .55F, .75F + level * .12F);
        }
        return new Effect(List.copyOf(blocks), devastation > 0 ? 0.78D : 0.65D,
            devastation > 0 ? "DEVASTACIÓN" : "EXCAVACIÓN");
    }

    private Effect jackhammer(Player player, Block origin, MineRegion mine, PickaxeData pickaxe) {
        int level = pickaxe.enchants().getOrDefault("JACKHAMMER", 0);
        double chance = jackhammerMinimumChance
            + (jackhammerMaximumChance - jackhammerMinimumChance) * Math.min(1D, level / 1000D);
        if (level == 0 || ThreadLocalRandom.current().nextDouble() >= chance)
            return Effect.none();
        ArrayList<Block> blocks = new ArrayList<>();
        for (int x = mine.minX(); x <= mine.maxX(); x++) add(blocks, origin, mine, x, origin.getY(), origin.getZ());
        for (int z = mine.minZ(); z <= mine.maxZ(); z++) add(blocks, origin, mine, origin.getX(), origin.getY(), z);
        if (!blocks.isEmpty()) {
            player.getWorld().spawnParticle(Particle.ELECTRIC_SPARK, origin.getLocation().add(.5, .5, .5),
                45, .2D, 2D, .2D, .08D);
            player.playSound(player.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .25F, 1.8F);
        }
        return new Effect(List.copyOf(blocks), 0.45D, "MARTILLO NEUMÁTICO");
    }

    private static void add(java.util.Collection<Block> output, Block origin, MineRegion mine, int x, int y, int z) {
        if (!mine.contains(origin.getWorld().getName(), x, y, z)) return;
        Block block = origin.getWorld().getBlockAt(x, y, z);
        if (!block.equals(origin) && block.getType() != Material.AIR) output.add(block);
    }

    public record Effect(List<Block> blocks, double xpFactor, String name) {
        static Effect none() { return new Effect(List.of(), 1D, ""); }
    }

    private static double[] values(YamlConfiguration yaml, String path, int required, double[] defaults) {
        java.util.List<Double> configured = yaml.getDoubleList(path);
        if (configured.size() != required) return defaults;
        double[] result = new double[required];
        for (int i = 0; i < required; i++) result[i] = Math.max(0D, Math.min(1D, configured.get(i)));
        return result;
    }
}
