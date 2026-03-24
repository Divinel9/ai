package dev.aicompanion.mod.combat.strategy;

import java.util.List;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public final class EvasionStrategy {
    static final int ZIGZAG_OFFSET = 3;
    static final int ZIGZAG_INTERVAL_BLOCKS = 5;
    static final double WITHER_SKULL_DODGE_DIST = 3.0D;
    static final double DRAGON_BREATH_RADIUS = 5.0D;
    static final double WARDEN_SONIC_RANGE = 15.0D;
    private static final float CLOSE_THREAT_DISTANCE = 4.0F;
    private static final String EVASION_BLAST_RETREAT = "blast_retreat";
    private static final String EVASION_SHIELD_BRACE = "shield_brace";
    private static final String EVASION_ZIGZAG = "zigzag_approach";
    private static final String EVASION_BACKSTEP = "backstep";
    private static final String EVASION_STRAFE = "strafe";

    public List<BlockPos> getZigzagPath(BlockPos from, BlockPos to) {
        if (from == null || to == null) {
            return List.of();
        }
        BlockPos mid = new BlockPos((from.getX() + to.getX()) / 2 + ZIGZAG_OFFSET, (from.getY() + to.getY()) / 2, (from.getZ() + to.getZ()) / 2);
        return List.of(from, mid, to);
    }

    public Vec3d evadeWitherSkull(double distToSkull) {
        double intensity = distToSkull <= WITHER_SKULL_DODGE_DIST ? 1.0D : Math.max(0.2D, WITHER_SKULL_DODGE_DIST / Math.max(distToSkull, 1.0D));
        return new Vec3d(0.0D, 0.0D, intensity);
    }

    public Vec3d evadeDragonBreath(double distToCloud) {
        double delta = Math.max(0.0D, DRAGON_BREATH_RADIUS - distToCloud) + 1.0D;
        return new Vec3d(delta, 0.0D, 0.0D);
    }

    public Vec3d evadeWardenSonicBoom(double distToWarden) {
        double retreat = distToWarden >= WARDEN_SONIC_RANGE ? 0.0D : (WARDEN_SONIC_RANGE - distToWarden) + 1.0D;
        return new Vec3d(-retreat, 0.0D, 0.0D);
    }

    public String selectEvasion(String threatType, float distance, boolean hasShield) {
        String normalizedThreat = threatType == null ? "" : threatType.toLowerCase();
        if (normalizedThreat.contains("creeper") || normalizedThreat.contains("explosion")) {
            return EVASION_BLAST_RETREAT;
        }
        if ((normalizedThreat.contains("arrow") || normalizedThreat.contains("skeleton") || normalizedThreat.contains("projectile")) && hasShield) {
            return EVASION_SHIELD_BRACE;
        }
        if (normalizedThreat.contains("arrow") || normalizedThreat.contains("skeleton") || normalizedThreat.contains("projectile")) {
            return EVASION_ZIGZAG;
        }
        if (distance <= CLOSE_THREAT_DISTANCE) {
            return EVASION_BACKSTEP;
        }
        return EVASION_STRAFE;
    }
}
