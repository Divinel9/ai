package dev.aicompanion.mod.gather;

final class FarmingModeSelector {
    static final int AUTO_MODE_MIN_LEVEL = 3;
    static final int MODE_AUTO = 2;
    static final int MODE_SEMI = 1;
    static final int MODE_MANUAL = 0;
    static final int MODE_CHANGE_COOLDOWN = 200;
    static final int SURVIVAL_FOOD_THRESHOLD = 12;
    static final int PROFIT_EMERALD_THRESHOLD = 8;
    static final String MODE_SURVIVAL = "survival";
    static final String MODE_PROFIT = "profit";
    static final String MODE_MIXED = "mixed";

    String selectMode(int automationLevel, boolean playerPresent) {
        if (playerPresent) {
            return "manual";
        }
        return automationLevel >= AUTO_MODE_MIN_LEVEL ? "auto" : "assisted";
    }

    int selectModeLevel(int automationLevel, boolean playerPresent) {
        if (playerPresent) {
            return MODE_MANUAL;
        }
        return automationLevel >= AUTO_MODE_MIN_LEVEL ? MODE_AUTO : MODE_SEMI;
    }

    String selectMode(int foodStock, int emeraldNeed, boolean hasBreedingAnimals) {
        if (Math.max(0, foodStock) < SURVIVAL_FOOD_THRESHOLD) {
            return MODE_SURVIVAL;
        }
        if (Math.max(0, emeraldNeed) >= PROFIT_EMERALD_THRESHOLD) {
            return MODE_PROFIT;
        }
        return hasBreedingAnimals ? MODE_MIXED : MODE_SURVIVAL;
    }

    String getModeDescription(String mode) {
        String safeMode = mode == null || mode.isBlank() ? MODE_SURVIVAL : mode;
        return switch (safeMode) {
            case MODE_PROFIT -> "farm:mode_desc:profit";
            case MODE_MIXED -> "farm:mode_desc:mixed";
            default -> "farm:mode_desc:survival";
        };
    }

    boolean shouldSwitchMode(String current, int foodStock) {
        String safeCurrent = current == null || current.isBlank() ? MODE_SURVIVAL : current;
        return MODE_PROFIT.equals(safeCurrent) && Math.max(0, foodStock) < SURVIVAL_FOOD_THRESHOLD;
    }

    String emitCode(String mode) {
        return "farm:mode=" + (mode == null || mode.isBlank() ? "manual" : mode);
    }
}
