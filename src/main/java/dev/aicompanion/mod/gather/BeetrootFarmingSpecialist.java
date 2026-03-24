package dev.aicompanion.mod.gather;

public final class BeetrootFarmingSpecialist {
    public String emitCode(int seedsPerPlant, int totalSeeds) {
        return "farm:beetroot:seed_pressure=" + (totalSeeds - seedsPerPlant);
    }
}
