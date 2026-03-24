package dev.aicompanion.mod.dialogue;

public final class FarmingStatusReport {
    public FarmReport report(String cropType, int readyCrops, int totalCrops, boolean hydrated, boolean replantNeeded) {
        int safeTotal = Math.max(totalCrops, 1);
        double readiness = Math.min(1.0D, Math.max(0.0D, (double) readyCrops / (double) safeTotal));
        String action = replantNeeded ? "replant" : readiness >= 0.5D ? "harvest" : hydrated ? "grow" : "hydrate";
        String message = "dialogue:farm:crop=" + sanitize(cropType)
            + ":ready=" + readyCrops
            + ":total=" + totalCrops
            + ":hydrated=" + hydrated;
        return new FarmReport(message, readiness, action);
    }

    private String sanitize(String cropType) {
        if (cropType == null || cropType.isBlank()) {
            return "crop";
        }
        return cropType.trim().toLowerCase();
    }

    public record FarmReport(String message, double readiness, String action) {
    }
}
