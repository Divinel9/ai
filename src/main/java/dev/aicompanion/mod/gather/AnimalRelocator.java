package dev.aicompanion.mod.gather;

import java.util.Locale;
import net.minecraft.util.math.BlockPos;

final class AnimalRelocator {
    static final int BASE_SPEED_SLOW = 4;
    static final int BASE_SPEED_NORMAL = 6;
    static final int BASE_SPEED_FAST = 8;

    record RelocationPlan(String animalType, BlockPos from, BlockPos to, int distance, int estimatedTicks, String lureItem) {}

    RelocationPlan planRelocation(String animalType, BlockPos from, BlockPos to) {
        BlockPos safeFrom = from == null ? BlockPos.ORIGIN : from;
        BlockPos safeTo = to == null ? BlockPos.ORIGIN : to;
        int distance = Math.abs(safeFrom.getX() - safeTo.getX())
            + Math.abs(safeFrom.getY() - safeTo.getY())
            + Math.abs(safeFrom.getZ() - safeTo.getZ());
        String safeAnimalType = normalize(animalType);
        return new RelocationPlan(
            safeAnimalType,
            safeFrom,
            safeTo,
            distance,
            estimateTime(distance, safeAnimalType),
            getLureItem(safeAnimalType)
        );
    }

    int estimateTime(int distance, String animalType) {
        int speed = switch (normalize(animalType)) {
            case "cow", "sheep" -> BASE_SPEED_SLOW;
            case "chicken", "rabbit" -> BASE_SPEED_FAST;
            default -> BASE_SPEED_NORMAL;
        };
        return Math.max(0, distance) * speed;
    }

    String getLureItem(String animalType) {
        return switch (normalize(animalType)) {
            case "cow", "sheep" -> "wheat";
            case "chicken" -> "seeds";
            case "pig" -> "carrot";
            case "rabbit" -> "dandelion";
            case "horse", "llama" -> "hay_bale";
            default -> "lead";
        };
    }

    String emitCode(String animalType, String fromPen, String toPen, int distance) {
        return "animal:relocate:type=" + normalize(animalType)
            + ":from=" + normalizePen(fromPen)
            + ":to=" + normalizePen(toPen)
            + ":distance=" + Math.max(0, distance);
    }

    String emitCode(String animal, int distance) {
        return "animal:relocate:type=" + normalize(animal) + ":distance=" + Math.max(0, distance);
    }

    private String normalize(String animalType) {
        return animalType == null || animalType.isBlank() ? "animal" : animalType.toLowerCase(Locale.ROOT);
    }

    private String normalizePen(String penId) {
        return penId == null || penId.isBlank() ? "primary" : penId.toLowerCase(Locale.ROOT);
    }
}
