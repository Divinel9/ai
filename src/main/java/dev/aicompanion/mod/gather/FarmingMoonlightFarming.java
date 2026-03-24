package dev.aicompanion.mod.gather;

final class FarmingMoonlightFarming {
    static final int MOON_PHASES = 8;

    record MoonlightCondition(int phase, double efficiencyModifier, boolean favorable) {}

    MoonlightCondition evaluateMoonlightCondition(long worldTime) {
        int phase = (int) Math.floorMod(worldTime / 24000L, MOON_PHASES);
        double modifier = switch (phase) {
            case 0 -> 1.15D;
            case 1, 7 -> 1.10D;
            case 2, 6 -> 1.05D;
            case 3, 5 -> 0.95D;
            default -> 0.90D;
        };
        return new MoonlightCondition(phase, modifier, modifier >= 1.0D);
    }

    String emitCode(MoonlightCondition condition) {
        MoonlightCondition normalized = condition == null ? new MoonlightCondition(0, 1.0D, true) : condition;
        return "farm:moonlight:phase=" + normalized.phase()
            + ":modifier=" + String.format(java.util.Locale.ROOT, "%.2f", normalized.efficiencyModifier())
            + ":favorable=" + normalized.favorable();
    }
}
