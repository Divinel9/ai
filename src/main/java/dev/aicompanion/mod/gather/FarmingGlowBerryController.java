package dev.aicompanion.mod.gather;

final class FarmingGlowBerryController {
    String emitCode(int vines, int berries, boolean lit) {
        return "farm:glow_berry:vines=" + Math.max(0, vines)
            + ":berries=" + Math.max(0, berries)
            + ":lit=" + lit;
    }
}
