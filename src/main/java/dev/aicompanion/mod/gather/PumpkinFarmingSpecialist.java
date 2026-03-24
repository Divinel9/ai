package dev.aicompanion.mod.gather;

public final class PumpkinFarmingSpecialist {
    public String emitCode(int stems, int pumpkins) {
        return "farm:pumpkin:harvest:stems=" + stems + ":pumpkins=" + pumpkins;
    }
}
