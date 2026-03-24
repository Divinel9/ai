package dev.aicompanion.mod.gather;

final class HarvestCelebration {
    static final int CELEBRATION_THRESHOLD = 64;

    boolean checkCelebration(int totalHarvest) {
        return totalHarvest >= CELEBRATION_THRESHOLD;
    }

    String emitCelebrationCode(int harvest) {
        return emitCelebrationCode(harvest, "crop");
    }

    String emitCelebrationCode(int harvest, String cropType) {
        return "farm:celebration:yield=" + Math.max(0, harvest) + ":crop=" + normalize(cropType);
    }

    int getMilestone(int harvest) {
        if (harvest < CELEBRATION_THRESHOLD) {
            return 0;
        }
        if (harvest < 500) {
            return 100;
        }
        if (harvest < 1000) {
            return 500;
        }
        return (harvest / 1000) * 1000;
    }

    private String normalize(String cropType) {
        return cropType == null || cropType.isBlank() ? "crop" : cropType.toLowerCase(java.util.Locale.ROOT);
    }
}
