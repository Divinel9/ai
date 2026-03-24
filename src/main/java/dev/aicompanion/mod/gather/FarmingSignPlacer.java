package dev.aicompanion.mod.gather;

final class FarmingSignPlacer {
    String emitCode(int signs, String label) {
        return "farm:sign_placer:signs=" + Math.max(0, signs)
            + ":label=" + GatherStringSupport.normalize(label, "field")
            + ":status=" + (signs > 0 ? "placed" : "pending");
    }
}
