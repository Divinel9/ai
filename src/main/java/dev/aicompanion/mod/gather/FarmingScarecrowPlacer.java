package dev.aicompanion.mod.gather;

final class FarmingScarecrowPlacer {
    String emitCode(int fieldArea, int hostileSightings) {
        int placements = Math.max(1, (int) Math.ceil(Math.max(1, fieldArea) / 64.0D));
        return "farm:scarecrow:placements=" + placements
            + ":hostiles=" + Math.max(0, hostileSightings)
            + ":coverage=" + Math.max(0, placements * 64);
    }
}
