package dev.aicompanion.mod.gather;

public final class BerryFarmSystem {
    public String emitCode(int ripe, boolean thornRisk) {
        return "farm:berry:ripe=" + ripe + ":thorn_risk=" + thornRisk;
    }
}
