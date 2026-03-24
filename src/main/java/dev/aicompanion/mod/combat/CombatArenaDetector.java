package dev.aicompanion.mod.combat;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.SpawnerBlock;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class CombatArenaDetector {
    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_COOLDOWN_TICKS = 100;
    private int cooldown;
    private String lastDetectedArena = "none";

    public String tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) {
                this.cooldown--;
                return "arena:" + this.lastDetectedArena;
            }
            this.cooldown = SCAN_COOLDOWN_TICKS;

            World world = companion.getWorld();
            BlockPos pos = companion.getBlockPos();

            if (world.getRegistryKey() == net.minecraft.world.World.END) {
                this.lastDetectedArena = "end_city";
                return "arena:detected:end_city:strategy=ranged_focus";
            }

            if (world.getDimension().ultrawarm()) {
                if (detectNetherFortress(world, pos)) {
                    this.lastDetectedArena = "nether_fortress";
                    return "arena:detected:nether_fortress:strategy=fire_resistance";
                }
            }

            if (detectSpawnerRoom(world, pos)) {
                this.lastDetectedArena = "spawner_room";
                return "arena:detected:spawner_room:strategy=destroy_spawner";
            }

            if (detectPillagerOutpost(world, pos)) {
                this.lastDetectedArena = "pillager_outpost";
                return "arena:detected:pillager_outpost:strategy=ranged_priority";
            }

            this.lastDetectedArena = "none";
            return "arena:none";
        } catch (Exception e) {
            return "arena:error";
        }
    }

    private boolean detectSpawnerRoom(World world, BlockPos center) {
        for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
            for (int dy = -4; dy <= 4; dy++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    if (world.getBlockState(center.add(dx, dy, dz)).getBlock() instanceof SpawnerBlock) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean detectNetherFortress(World world, BlockPos center) {
        int netherBrickCount = 0;
        for (int dx = -8; dx <= 8; dx += 2) {
            for (int dy = -4; dy <= 4; dy += 2) {
                for (int dz = -8; dz <= 8; dz += 2) {
                    if (world.getBlockState(center.add(dx, dy, dz)).isOf(Blocks.NETHER_BRICKS)) {
                        netherBrickCount++;
                    }
                }
            }
        }
        return netherBrickCount >= 10;
    }

    private boolean detectPillagerOutpost(World world, BlockPos center) {
        int darkOakCount = 0;
        for (int dx = -12; dx <= 12; dx += 2) {
            for (int dy = -2; dy <= 8; dy += 2) {
                for (int dz = -12; dz <= 12; dz += 2) {
                    if (world.getBlockState(center.add(dx, dy, dz)).isOf(Blocks.DARK_OAK_LOG)
                        || world.getBlockState(center.add(dx, dy, dz)).isOf(Blocks.DARK_OAK_PLANKS)) {
                        darkOakCount++;
                    }
                }
            }
        }
        return darkOakCount >= 15;
    }

    public String getLastDetectedArena() {
        return this.lastDetectedArena;
    }
}
