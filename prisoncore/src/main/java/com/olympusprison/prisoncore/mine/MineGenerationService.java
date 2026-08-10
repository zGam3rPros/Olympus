package com.olympusprison.prisoncore.mine;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.ArrayList;
import java.util.List;

public final class MineGenerationService {
    private static final int FRAME_WIDTH = 5;
    private final JavaPlugin plugin;
    private final MineWorldService worlds;
    private final MineService mines;
    private final int maximumBlocksPerTick;
    private final Map<Long, CompletableFuture<MineRegion>> active = new ConcurrentHashMap<>();

    public MineGenerationService(JavaPlugin plugin, MineWorldService worlds, MineService mines,
                                 int maximumBlocksPerTick) {
        this.plugin = plugin;
        this.worlds = worlds;
        this.mines = mines;
        this.maximumBlocksPerTick = maximumBlocksPerTick;
    }

    public CompletableFuture<MineRegion> prepare(MineRegion requested) {
        if (requested.state() == MineState.READY) return CompletableFuture.completedFuture(requested);
        return active.computeIfAbsent(requested.id(), ignored -> begin(requested));
    }

    private CompletableFuture<MineRegion> begin(MineRegion requested) {
        CompletableFuture<MineRegion> future = new CompletableFuture<>();
        MineRegion generating = requested.withState(MineState.GENERATING);
        mines.persist(generating).whenComplete((ignored, persistenceError) -> {
            if (persistenceError != null) {
                active.remove(requested.id());
                future.completeExceptionally(persistenceError);
                return;
            }
            plugin.getServer().getScheduler().runTask(plugin,
                () -> runBatches(generating, future));
        });
        return future;
    }

    private void runBatches(MineRegion region, CompletableFuture<MineRegion> future) {
        World world = worlds.ensureWorld();
        List<Placement> protection = protection(region);
        new BukkitRunnable() {
            private int pitIndex;
            private int frameIndex;
            private int decorationIndex;
            private int protectionIndex;

            @Override
            public void run() {
                try {
                    int budget = maximumBlocksPerTick;
                    while (budget > 0 && pitIndex < region.totalBlocks()) {
                        int xOffset = pitIndex % region.sizeX();
                        int yz = pitIndex / region.sizeX();
                        int zOffset = yz % region.sizeZ();
                        int yOffset = yz / region.sizeZ();
                        world.getBlockAt(region.minX() + xOffset, region.minY() + yOffset,
                            region.minZ() + zOffset).setType(Material.STONE, false);
                        pitIndex++; budget--;
                    }

                    int outerX = region.sizeX() + FRAME_WIDTH * 2;
                    int outerZ = region.sizeZ() + FRAME_WIDTH * 2;
                    int frameTotal = outerX * outerZ;
                    while (budget > 0 && pitIndex >= region.totalBlocks() && frameIndex < frameTotal) {
                        int dx = frameIndex % outerX;
                        int dz = frameIndex / outerX;
                        int x = region.minX() - FRAME_WIDTH + dx;
                        int z = region.minZ() - FRAME_WIDTH + dz;
                        boolean overPit = x >= region.minX() && x <= region.maxX()
                            && z >= region.minZ() && z <= region.maxZ();
                        if (!overPit) {
                            boolean outerEdge = dx == 0 || dz == 0 || dx == outerX - 1 || dz == outerZ - 1;
                            boolean goldCorner = (dx <= 1 || dx >= outerX - 2) && (dz <= 1 || dz >= outerZ - 2);
                            boolean bedrockRim = x == region.minX() - 1 || x == region.maxX() + 1
                                || z == region.minZ() - 1 || z == region.maxZ() + 1;
                            Material material = bedrockRim ? Material.BEDROCK : goldCorner ? Material.GOLD_BLOCK
                                : outerEdge ? Material.POLISHED_BLACKSTONE_BRICKS : Material.SMOOTH_QUARTZ;
                            world.getBlockAt(x, region.maxY() + 1, z).setType(material, false);
                        }
                        frameIndex++; budget--;
                    }

                    while (budget > 0 && frameIndex >= frameTotal && protectionIndex < protection.size()) {
                        Placement placement = protection.get(protectionIndex++);
                        world.getBlockAt(placement.x(), placement.y(), placement.z())
                            .setType(placement.material(), false);
                        budget--;
                    }

                    while (budget > 0 && protectionIndex >= protection.size() && decorationIndex < 20) {
                        placeDecoration(world, region, decorationIndex++);
                        budget--;
                    }

                    if (pitIndex >= region.totalBlocks() && frameIndex >= frameTotal
                            && protectionIndex >= protection.size() && decorationIndex >= 20) {
                        cancel();
                        MineRegion ready = region.withRemainingBlocks(region.totalBlocks()).withState(MineState.READY);
                        mines.persist(ready).whenComplete((ignored, error) -> {
                            active.remove(region.id());
                            if (error == null) future.complete(ready); else future.completeExceptionally(error);
                        });
                    }
                } catch (Exception exception) {
                    cancel();
                    active.remove(region.id());
                    future.completeExceptionally(exception);
                }
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    private List<Placement> protection(MineRegion region) {
        ArrayList<Placement> blocks = new ArrayList<>();
        // Bedrock floor: destructive enchants can never open the mine into the void.
        for (int x = region.minX(); x <= region.maxX(); x++)
            for (int z = region.minZ(); z <= region.maxZ(); z++)
                blocks.add(new Placement(x, region.minY() - 1, z, Material.BEDROCK));
        // Bedrock shell: visible borders appear naturally as the mine is emptied.
        for (int y = region.minY(); y <= region.maxY(); y++) {
            for (int z = region.minZ(); z <= region.maxZ(); z++) {
                blocks.add(new Placement(region.minX() - 1, y, z, Material.BEDROCK));
                blocks.add(new Placement(region.maxX() + 1, y, z, Material.BEDROCK));
            }
            for (int x = region.minX() - 1; x <= region.maxX() + 1; x++) {
                blocks.add(new Placement(x, y, region.minZ() - 1, Material.BEDROCK));
                blocks.add(new Placement(x, y, region.maxZ() + 1, Material.BEDROCK));
            }
        }
        // Three-block invisible railing around the outside of the Olympus platform.
        int minX = region.minX() - FRAME_WIDTH;
        int maxX = region.maxX() + FRAME_WIDTH;
        int minZ = region.minZ() - FRAME_WIDTH;
        int maxZ = region.maxZ() + FRAME_WIDTH;
        for (int y = region.maxY() + 2; y <= region.maxY() + 4; y++) {
            for (int x = minX; x <= maxX; x++) {
                blocks.add(new Placement(x, y, minZ, Material.BARRIER));
                blocks.add(new Placement(x, y, maxZ, Material.BARRIER));
            }
            for (int z = minZ + 1; z < maxZ; z++) {
                blocks.add(new Placement(minX, y, z, Material.BARRIER));
                blocks.add(new Placement(maxX, y, z, Material.BARRIER));
            }
        }
        return blocks;
    }

    private record Placement(int x, int y, int z, Material material) {}

    private void placeDecoration(World world, MineRegion region, int index) {
        int corner = index / 5;
        int height = index % 5;
        int x = (corner % 2 == 0) ? region.minX() - 3 : region.maxX() + 3;
        int z = (corner < 2) ? region.minZ() - 3 : region.maxZ() + 3;
        Material material = height == 4 ? Material.SOUL_LANTERN : Material.CHISELED_QUARTZ_BLOCK;
        world.getBlockAt(x, region.maxY() + 2 + height, z).setType(material, false);
    }
}
