package dev.aicompanion.mod.gather;

final class UtilityElytraController {
    String emitCode(int durability, boolean rockets, boolean repaired) {
        return "utility:elytra:durability=" + Math.max(0, durability)
            + ":rockets=" + rockets
            + ":repaired=" + repaired;
    }
}
