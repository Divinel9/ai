package dev.aicompanion.mod.gather;

final class FarmingLichenController {
    String emitCode(int faces, int glow, boolean watered) {
        return "farm:lichen:faces=" + Math.max(0, faces)
            + ":glow=" + Math.max(0, glow)
            + ":watered=" + watered;
    }
}
