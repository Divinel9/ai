package dev.aicompanion.mod.gather;

import java.util.Comparator;
import java.util.List;
import net.minecraft.util.math.BlockPos;

final class AnimalBabyProtector {
    static final int BABY_PROTECTION_RADIUS = 12;

    List<String> prioritizeBabyProtection(List<String> nearbyEntities, BlockPos penCenter) {
        if (nearbyEntities == null || nearbyEntities.isEmpty()) {
            return List.of();
        }
        return nearbyEntities.stream()
            .filter(java.util.Objects::nonNull)
            .map(entity -> entity.toLowerCase(java.util.Locale.ROOT))
            .filter(entity -> entity.contains("zombie") || entity.contains("wolf") || entity.contains("fox") || entity.contains("skeleton"))
            .sorted(Comparator.comparingInt(this::threatScore).reversed())
            .map(entity -> "animal:baby_protection:threat=" + entity)
            .toList();
    }

    private int threatScore(String entity) {
        if (entity.contains("zombie")) {
            return 4;
        }
        if (entity.contains("wolf")) {
            return 3;
        }
        if (entity.contains("fox")) {
            return 2;
        }
        return 1;
    }
}
