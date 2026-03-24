package dev.aicompanion.mod.gather;

final class UtilityBeaconAdvisor {
    static final int BEACON_PYRAMID_MAX_LAYERS = 4;

    record BeaconAdvice(int layers, String effect) {}

    BeaconAdvice adviseBeaconSetup(int availableBlocks, String preferredEffect) {
        int normalizedBlocks = Math.max(0, availableBlocks);
        int layers = Math.min(BEACON_PYRAMID_MAX_LAYERS, normalizedBlocks / 34);
        return new BeaconAdvice(Math.max(1, layers), normalize(preferredEffect));
    }

    int getRequiredBlocks(int layers) {
        int safeLayers = Math.max(1, Math.min(BEACON_PYRAMID_MAX_LAYERS, layers));
        return switch (safeLayers) {
            case 1 -> 9;
            case 2 -> 34;
            case 3 -> 83;
            default -> 164;
        };
    }

    String getRecommendedEffect(boolean miningFocus, boolean combatFocus) {
        if (combatFocus) {
            return "strength";
        }
        if (miningFocus) {
            return "haste";
        }
        return "speed";
    }

    String emitCode(BeaconAdvice advice) {
        BeaconAdvice safeAdvice = advice == null ? new BeaconAdvice(1, "speed") : advice;
        return "utility:beacon:layers=" + safeAdvice.layers() + ":effect=" + safeAdvice.effect();
    }

    private String normalize(String value) {
        return value == null || value.isBlank() ? "speed" : value.toLowerCase(java.util.Locale.ROOT);
    }
}
