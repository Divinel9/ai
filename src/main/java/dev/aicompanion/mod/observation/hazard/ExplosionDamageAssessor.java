package dev.aicompanion.mod.observation.hazard;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.entity.LivingEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class ExplosionDamageAssessor {
    public static final float CREEPER_EXPLOSION_POWER = 3.0f;
    private static final double DAMAGE_DECAY_FACTOR = 0.5D;
    private static final double BLOCKING_REDUCTION = 0.2D;

    public ExplosionReport assessDamage(ServerWorld world, BlockPos epicenter, float power) {
        if (world == null || epicenter == null) {
            return assessDamage(power, 0, 0);
        }
        int radius = Math.max(1, (int) Math.ceil(power * 2.0F));
        int exposedBlocks = 0;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    BlockPos sample = epicenter.add(dx, dy, dz);
                    if (!world.getBlockState(sample).isAir() && sample.isWithinDistance(epicenter, radius)) {
                        exposedBlocks++;
                    }
                }
            }
        }
        int affectedEntities = world.getEntitiesByClass(LivingEntity.class, Box.of(epicenter.toCenterPos(), radius * 2.0D, radius * 2.0D, radius * 2.0D), LivingEntity::isAlive).size();
        return assessDamage(power, exposedBlocks, affectedEntities);
    }

    public ExplosionRisk assessRisk(ServerWorld world, BlockPos epicenter, double power) {
        if (world == null || epicenter == null) {
            return new ExplosionRisk(0.0D, 0.0D, 0.0D);
        }
        int radius = Math.max(1, (int) Math.ceil(power * 2.0D));
        double coverReduction = estimateCoverReduction(world, epicenter, radius);
        double blockDamage = Math.max(0.0D, exposedBlockRatio(world, epicenter, radius) * power * (1.0D - coverReduction));
        double entityDamage = Math.max(0.0D, world.getEntitiesByClass(LivingEntity.class, new Box(epicenter).expand(radius), LivingEntity::isAlive).size() * power * DAMAGE_DECAY_FACTOR);
        double total = Math.min(1.0D, ((blockDamage + entityDamage) / Math.max(1.0D, radius * 10.0D)));
        return new ExplosionRisk(blockDamage, entityDamage, total);
    }

    static ExplosionReport assessDamage(float power, int exposedBlocks, int affectedEntities) {
        int radius = Math.max(1, (int) Math.ceil(power * 2.0F));
        int blockDamage = Math.max(0, Math.min(exposedBlocks, radius * radius * 8));
        int entityDamage = Math.max(0, affectedEntities * radius * 2);
        return new ExplosionReport(radius, blockDamage, entityDamage);
    }

    private static double exposedBlockRatio(ServerWorld world, BlockPos epicenter, int radius) {
        int exposedBlocks = 0;
        int samples = 0;
        for (BlockPos sample : BlockPos.iterate(epicenter.add(-radius, -radius, -radius), epicenter.add(radius, radius, radius))) {
            if (!sample.isWithinDistance(epicenter, radius)) {
                continue;
            }
            samples++;
            if (!world.getBlockState(sample).isAir()) {
                exposedBlocks++;
            }
        }
        return samples == 0 ? 0.0D : exposedBlocks / (double) samples;
    }

    private static double estimateCoverReduction(ServerWorld world, BlockPos epicenter, int radius) {
        int blocking = 0;
        int samples = 0;
        for (BlockPos sample : BlockPos.iterate(epicenter.add(-radius, 0, -radius), epicenter.add(radius, 1, radius))) {
            samples++;
            if (world.getBlockState(sample).blocksMovement()) {
                blocking++;
            }
        }
        return samples == 0 ? 0.0D : Math.min(BLOCKING_REDUCTION, (blocking / (double) samples) * BLOCKING_REDUCTION);
    }

    public record ExplosionReport(int blastRadius, int destroyedBlockEstimate, int entityDamageEstimate) {
        public ExplosionReport {
            blastRadius = Math.max(1, blastRadius);
            destroyedBlockEstimate = Math.max(0, destroyedBlockEstimate);
            entityDamageEstimate = Math.max(0, entityDamageEstimate);
        }
    }

    public record ExplosionRisk(double blockDamageScore, double entityDamageScore, double totalRisk) {
        public ExplosionRisk {
            blockDamageScore = Math.max(0.0D, blockDamageScore);
            entityDamageScore = Math.max(0.0D, entityDamageScore);
            totalRisk = Math.max(0.0D, Math.min(1.0D, totalRisk));
        }
    }
}
