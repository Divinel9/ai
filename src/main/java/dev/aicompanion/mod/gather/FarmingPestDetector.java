package dev.aicompanion.mod.gather;

final class FarmingPestDetector {
    String emitCode(String cropType, int hostileCount, int damagedStems) {
        int pressure = Math.max(0, hostileCount) * 10 + Math.max(0, damagedStems) * 4;
        String threat = pressure >= 40 ? "high" : pressure >= 20 ? "medium" : "low";
        return "farm:pest_detector:crop=" + GatherStringSupport.normalize(cropType, "crop")
            + ":threat=" + threat
            + ":hostiles=" + Math.max(0, hostileCount)
            + ":damage=" + Math.max(0, damagedStems);
    }
}
