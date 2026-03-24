package dev.aicompanion.mod.gather;

public final class FlowerFarmSystem {
    public String emitCode(int varieties, int dyeable) {
        return "farm:flower:varieties=" + varieties + ":dyeable=" + dyeable;
    }
}
