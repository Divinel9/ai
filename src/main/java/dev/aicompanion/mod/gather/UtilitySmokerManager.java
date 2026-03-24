package dev.aicompanion.mod.gather;

final class UtilitySmokerManager {
    String emitCode(String food, int count, boolean fuel) {
        return "utility:smoker:food=" + GatherStringSupport.normalize(food, "food")
            + ":count=" + Math.max(0, count)
            + ":fuel=" + fuel;
    }
}
