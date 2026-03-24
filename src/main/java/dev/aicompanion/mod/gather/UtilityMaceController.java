package dev.aicompanion.mod.gather;

final class UtilityMaceController {
    String emitCode(int durability, boolean smashReady, int fallHeight) {
        return "utility:mace:durability=" + Math.max(0, durability)
            + ":smash=" + smashReady
            + ":fall_height=" + Math.max(0, fallHeight);
    }
}
