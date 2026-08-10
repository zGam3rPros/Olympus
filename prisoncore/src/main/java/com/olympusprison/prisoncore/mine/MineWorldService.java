package com.olympusprison.prisoncore.mine;

import org.bukkit.GameRule;
import org.bukkit.World;
import org.bukkit.WorldCreator;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.plugin.java.JavaPlugin;
import java.util.Random;

public final class MineWorldService {
    public static final String WORLD_NAME = "mines_world";
    private final JavaPlugin plugin;
    private World world;

    public MineWorldService(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public World ensureWorld() {
        if (world != null) return world;
        world = plugin.getServer().getWorld(WORLD_NAME);
        if (world == null) {
            world = new WorldCreator(WORLD_NAME).generator(new VoidGenerator())
                .generateStructures(false).createWorld();
        }
        if (world == null) throw new IllegalStateException("Could not create " + WORLD_NAME);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.DO_WEATHER_CYCLE, false);
        world.setGameRule(GameRule.DO_DAYLIGHT_CYCLE, false);
        world.setTime(6000);
        world.setStorm(false);
        return world;
    }

    @SuppressWarnings("deprecation")
    private static final class VoidGenerator extends ChunkGenerator {
        @Override
        public ChunkData generateChunkData(World world, Random random, int chunkX, int chunkZ, BiomeGrid biome) {
            return createChunkData(world);
        }
    }
}
