package dev.aicompanion.mod.gather;

final class UtilityTNTIgniter {
    String emitCode(int tnt, String trigger, boolean safe) {
        return "utility:tnt:tnt=" + Math.max(0, tnt)
            + ":trigger=" + GatherStringSupport.normalize(trigger, "flint_and_steel")
            + ":safe=" + safe;
    }
}
