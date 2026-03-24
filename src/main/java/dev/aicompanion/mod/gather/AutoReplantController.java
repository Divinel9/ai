package dev.aicompanion.mod.gather;

import java.util.Locale;
import java.util.Map;

final class AutoReplantController {
    boolean canReplant(String cropType, Map<String, Integer> inventory) {
        String seed = getSeedForCrop(cropType);
        if (seed.isBlank()) {
            return false;
        }
        return inventory != null && inventory.getOrDefault(seed, 0) > 0;
    }

    String getSeedForCrop(String cropType) {
        if (cropType == null || cropType.isBlank()) {
            return "";
        }
        return switch (cropType.toLowerCase(Locale.ROOT)) {
            case "wheat" -> "wheat_seeds";
            case "carrot" -> "carrot";
            case "potato" -> "potato";
            case "beetroot" -> "beetroot_seeds";
            default -> "";
        };
    }

    String emitCode(String cropType, int count) {
        return "farm:replant:crop=" + (cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT))
            + ":count=" + Math.max(0, count);
    }

    String noSeedsCode(String cropType) {
        return "farm:replant:no_seeds:crop=" + (cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(Locale.ROOT));
    }
}
