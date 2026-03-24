package dev.aicompanion.mod.gather;

final class FarmingPumpkinMelonController {
    private final PumpkinFarmingSpecialist pumpkinFarmingSpecialist = new PumpkinFarmingSpecialist();

    String emitCode(String cropType, int stems, int harvestable) {
        String normalized = cropType == null || cropType.isBlank() ? "pumpkin" : cropType.toLowerCase(java.util.Locale.ROOT);
        if ("melon".equals(normalized)) {
            return "farm:melon:controller:stems=" + Math.max(0, stems) + ":harvest=" + Math.max(0, harvestable);
        }
        return this.pumpkinFarmingSpecialist.emitCode(stems, harvestable) + ":mode=controller";
    }
}
