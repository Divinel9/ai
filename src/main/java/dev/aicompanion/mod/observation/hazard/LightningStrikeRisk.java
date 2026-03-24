package dev.aicompanion.mod.observation.hazard;

import dev.aicompanion.mod.observation.scanner.SkyExposureCalculator;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;

public final class LightningStrikeRisk {
    public static final double LIGHTNING_HIGH_RISK = 0.6D;
    private static final double EXPOSED_RISK_BASE = 0.01D;
    private static final double LIGHTNING_ROD_SAFE_RADIUS = 8.0D;
    private static final double HEIGHT_RISK_BONUS = 0.005D;

    private final SkyExposureCalculator skyExposureCalculator = new SkyExposureCalculator();

    public double assessLightningRisk(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null) {
            return 0.0D;
        }
        int surfaceY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
        int heightDelta = Math.max(0, pos.getY() - surfaceY);
        double base = assessLightningRisk(world.isThundering(), this.skyExposureCalculator.calculateExposure(world, pos), heightDelta);
        if (nearestLightningRodDistance(world, pos) <= LIGHTNING_ROD_SAFE_RADIUS) {
            return 0.0D;
        }
        return base;
    }

    static double assessLightningRisk(boolean thundering, double exposure, int heightDelta) {
        if (!thundering) {
            return 0.0D;
        }
        double safeExposure = Math.max(0.0D, Math.min(1.0D, exposure));
        double heightRisk = Math.min(1.0D, Math.max(0.0D, heightDelta) / 16.0D);
        return Math.max(0.0D, Math.min(1.0D, EXPOSED_RISK_BASE + (safeExposure * 0.75D) + (heightRisk * 0.25D)));
    }

    public double assessRisk(ServerWorld world, BlockPos pos) {
        if (world == null || pos == null || !world.isThundering()) {
            return 0.0D;
        }
        double exposure = this.skyExposureCalculator.calculateExposure(world, pos);
        int topY = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()) - 1;
        double heightComponent = Math.max(0.0D, pos.getY() - topY) * HEIGHT_RISK_BONUS;
        double rodDistance = nearestLightningRodDistance(world, pos);
        double rodProtection = rodDistance <= LIGHTNING_ROD_SAFE_RADIUS ? 1.0D - (rodDistance / LIGHTNING_ROD_SAFE_RADIUS) : 0.0D;
        double risk = assessLightningRisk(true, exposure, (int) Math.max(0L, pos.getY() - topY)) + heightComponent - rodProtection;
        return Math.max(0.0D, Math.min(1.0D, risk));
    }

    private double nearestLightningRodDistance(ServerWorld world, BlockPos pos) {
        double best = Double.POSITIVE_INFINITY;
        for (BlockPos candidate : BlockPos.iterate(pos.add(-8, -4, -8), pos.add(8, 4, 8))) {
            if (!world.getBlockState(candidate).isOf(Blocks.LIGHTNING_ROD)) {
                continue;
            }
            best = Math.min(best, Math.sqrt(candidate.getSquaredDistance(pos)));
        }
        return best;
    }
}
