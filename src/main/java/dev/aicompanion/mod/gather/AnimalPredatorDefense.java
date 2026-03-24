package dev.aicompanion.mod.gather;

import net.minecraft.util.math.BlockPos;

final class AnimalPredatorDefense {
    static final int PREDATOR_ALERT_RADIUS = 16;

    String activateDefense(String predatorType, BlockPos predatorPos, BlockPos penPos) {
        String normalizedPredator = predatorType == null || predatorType.isBlank()
            ? "predator"
            : predatorType.toLowerCase(java.util.Locale.ROOT);
        double distance = predatorPos == null || penPos == null ? Double.POSITIVE_INFINITY : Math.sqrt(predatorPos.getSquaredDistance(penPos));
        String mode = distance <= PREDATOR_ALERT_RADIUS ? "engage" : "monitor";
        return "animal:predator_defense:type=" + normalizedPredator + ":mode=" + mode;
    }
}
