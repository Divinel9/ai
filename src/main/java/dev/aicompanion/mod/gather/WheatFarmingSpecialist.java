package dev.aicompanion.mod.gather;

public final class WheatFarmingSpecialist {
    public String emitCode(int reserve, int total, int emeraldRate) {
        int emeralds = total / (32 * emeraldRate) * emeraldRate;
        return "farm:wheat:seed_cycle:reserve=" + reserve + ":emeralds=" + emeralds;
    }
}
