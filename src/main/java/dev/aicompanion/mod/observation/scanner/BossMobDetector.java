package dev.aicompanion.mod.observation.scanner;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.entity.Entity;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;

public final class BossMobDetector {
    public static final int BOSS_DETECT_RADIUS = 64;
    public static final Set<String> BOSS_MOBS = Set.of("ender_dragon", "wither", "elder_guardian", "warden", "pillager_captain");

    public Optional<String> detect(String mobId, double distance) {
        if (mobId == null || mobId.isBlank() || distance > BOSS_DETECT_RADIUS) {
            return Optional.empty();
        }
        String normalized = mobId.toLowerCase(Locale.ROOT);
        if (!BOSS_MOBS.contains(normalized)) {
            return Optional.empty();
        }
        return Optional.of("observation:boss_detected:type=" + normalized
            + ":distance=" + String.format(Locale.ROOT, "%.1f", Math.max(0.0D, distance)));
    }

    public boolean isBoss(String entityType) {
        if (entityType == null || entityType.isBlank()) {
            return false;
        }
        return BOSS_MOBS.contains(entityType.toLowerCase(Locale.ROOT));
    }

    public int getThreatLevel(String bossType) {
        if (!isBoss(bossType)) {
            return 0;
        }
        return switch (bossType.toLowerCase(Locale.ROOT)) {
            case "ender_dragon" -> 10;
            case "wither" -> 9;
            case "warden" -> 9;
            case "elder_guardian" -> 8;
            case "pillager_captain" -> 6;
            default -> 5;
        };
    }

    public String getRecommendedGear(String bossType) {
        if (!isBoss(bossType)) {
            return "observation:boss_gear:none";
        }
        return switch (bossType.toLowerCase(Locale.ROOT)) {
            case "ender_dragon" -> "observation:boss_gear:bow_slow_falling";
            case "wither" -> "observation:boss_gear:smite_milk";
            case "warden" -> "observation:boss_gear:stealth_ranged";
            case "elder_guardian" -> "observation:boss_gear:water_breathing";
            default -> "observation:boss_gear:combat_ready";
        };
    }

    public boolean shouldEngage(String bossType, double health, boolean hasTeam) {
        int threat = getThreatLevel(bossType);
        if (threat <= 0) {
            return false;
        }
        if (threat >= 8 && !hasTeam) {
            return health >= 18.0D;
        }
        return health >= 12.0D;
    }

    public String emitBossAlert(String bossType) {
        String normalized = bossType == null || bossType.isBlank() ? "unknown" : bossType.toLowerCase(Locale.ROOT);
        return "observation:boss_alert:type=" + normalized;
    }

    public java.util.List<BossObservation> detect(ServerWorld world, BlockPos center) {
        if (world == null || center == null) {
            return java.util.List.of();
        }
        java.util.List<BossObservation> bosses = new java.util.ArrayList<>();
        for (Entity entity : world.getOtherEntities(null, new Box(center).expand(BOSS_DETECT_RADIUS), Entity::isAlive)) {
            String entityId = Registries.ENTITY_TYPE.getId(entity.getType()).getPath();
            if (!isBoss(entityId)) {
                continue;
            }
            bosses.add(new BossObservation(entityId, Math.sqrt(entity.getBlockPos().getSquaredDistance(center)), entity.getBlockPos().toImmutable()));
        }
        bosses.sort(java.util.Comparator.comparingDouble(BossObservation::distance));
        return java.util.List.copyOf(bosses);
    }

    public record BossObservation(String bossType, double distance, BlockPos pos) {
        public BossObservation {
            bossType = bossType == null || bossType.isBlank() ? "unknown" : bossType;
            distance = Math.max(0.0D, distance);
            pos = pos == null ? BlockPos.ORIGIN : pos.toImmutable();
        }
    }
}
